package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.DiditSessionResponse;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.dtos.response.VerificationSessionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.VerificationRequest;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationRequestRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Flujo hosteado de Didit: crea la sesión, devuelve la URL, procesa el webhook y
 * reconcilia por polling cuando la entrega no llega.
 *
 * <p>
 * No guarda documentos ni fecha de nacimiento: el proveedor conserva la
 * evidencia y aquí solo queda el estado y el identificador de sesión.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DiditVerificationService {

	private static final String PROVIDER = "DIDIT";

	private static final String ACTOR = "didit";

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final VerificationRequestRepository requestRepository;

	private final ModerationAuditService moderationAuditService;

	private final DiditClient diditClient;

	private final FunnelService funnelService;

	private final AdService adService;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${app.frontend.url:http://localhost:4200}")
	private String frontendUrl;

	@Value("${didit.callback-url:}")
	private String configuredCallbackUrl;

	@Value("${app.verification.scheduler-enabled:true}")
	private boolean schedulerEnabled;

	@Value("${app.verification.reconcile-lookback-hours:48}")
	private long reconcileLookbackHours;

	@Value("${app.verification.expiry-hours:168}")
	private long expiryHours;

	@Transactional
	public VerificationSessionDto createSession(String email, Long profileId) {
		User user = findUser(email);
		Account account = user.getAccount();

		Profile profile = null;
		VerificationLevel level = VerificationLevel.ACCOUNT;

		if (profileId != null) {
			profile = findOwnedProfile(user, profileId);
			level = VerificationLevel.PROFILE;

			if (profile.getVerificationStatus() == VerificationStatus.VERIFIED
					|| (profile.getVerificationLevel() != null && profile.getVerificationLevel() != com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE)) {
				throw new BusinessRuleException("This profile is already verified");
			}
			if (requestRepository.existsByProfile_IdAndLevelAndStatus(profileId, VerificationLevel.PROFILE,
					VerificationRequestStatus.PENDING)) {
				throw new BusinessRuleException("A verification request is already pending for this profile");
			}
		} else {
			boolean accountVerified = account.getIdentity() != null
					|| requestRepository.existsByAccount_IdAccountAndLevelAndStatus(account.getIdAccount(),
							VerificationLevel.ACCOUNT, VerificationRequestStatus.APPROVED);
			if (accountVerified) {
				throw new BusinessRuleException("This account is already verified");
			}
			if (requestRepository.existsByAccount_IdAccountAndLevelAndStatus(account.getIdAccount(),
					VerificationLevel.ACCOUNT, VerificationRequestStatus.PENDING)) {
				throw new BusinessRuleException("A verification request is already pending for this account");
			}
		}

		VerificationRequest request = new VerificationRequest();
		request.setAccount(account);
		request.setProfile(profile);
		request.setLevel(level);
		request.setStatus(VerificationRequestStatus.PENDING);
		request.setProvider(PROVIDER);
		request.setSubmittedAt(Instant.now());
		requestRepository.save(request);

		DiditSessionResponse session = diditClient.createSession("verification-" + request.getId(),
				callbackUrl());

		request.setProviderReference(session.getSessionId());
		requestRepository.save(request);

		moderationAuditService.record(email, "VERIFICATION_SESSION_CREATED", "VERIFICATION",
				String.valueOf(request.getId()), PROVIDER + " " + session.getSessionId());
		funnelService.record(FunnelService.AGE_CHECK_STARTED, account.getIdAccount(),
				profile == null ? null : profile.getId());

		return new VerificationSessionDto(session.getSessionId(), session.getUrl());
	}

	@Transactional
	public void handleWebhook(byte[] rawBody) {
		JsonNode payload;
		try {
			payload = objectMapper.readTree(rawBody);
		} catch (Exception exception) {
			log.warn("Didit webhook with invalid JSON: {}", exception.getMessage());
			return;
		}

		String webhookType = text(payload, "webhook_type");
		if (!"status.updated".equals(webhookType)) {
			log.debug("Didit webhook ignored: type {}", webhookType);
			return;
		}

		VerificationRequest request = findRequest(payload);
		if (request == null) {
			log.warn("Didit webhook for unknown session {}", text(payload, "session_id"));
			return;
		}

		boolean applied = applyStatus(request, text(payload, "status"), text(payload, "event_id"),
				epoch(payload, "created_at"));
		if (!applied) {
			return;
		}

		requestRepository.save(request);
		moderationAuditService.record(ACTOR, "VERIFICATION_PROVIDER_UPDATE", "VERIFICATION",
				String.valueOf(request.getId()), text(payload, "status"));
	}

	/**
	 * Botón "Refresh status": consulta el proveedor para una solicitud concreta.
	 */
	@Transactional
	public VerificationDto refreshMyRequest(String email, Long requestId) {
		User user = findUser(email);
		VerificationRequest request = requestRepository.findByIdWithDetails(requestId)
				.orElseThrow(() -> new ResourceNotFoundException("Verification request not found: " + requestId));

		if (!request.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Verification request not found: " + requestId);
		}
		if (!request.isPending()) {
			return toDto(request);
		}
		if (!PROVIDER.equals(request.getProvider()) || !notBlank(request.getProviderReference())) {
			throw new BusinessRuleException("This request has no automatic provider status");
		}

		String status = diditClient.fetchStatus(request.getProviderReference());
		if (status == null) {
			throw new BusinessRuleException("The provider has no result yet. Try again in a few minutes.");
		}

		applyStatus(request, status, null, Instant.now());
		requestRepository.save(request);

		moderationAuditService.record(email, "VERIFICATION_PROVIDER_REFRESH", "VERIFICATION",
				String.valueOf(requestId), status);

		return toDto(request);
	}

	/**
	 * Reconciliación: si el webhook no llega (por ejemplo en local), consulta el
	 * estado de las solicitudes recientes.
	 */
	@Scheduled(fixedDelayString = "${app.verification.reconcile-ms:300000}")
	@Transactional
	public void reconcilePendingProviderRequests() {
		if (!schedulerEnabled) {
			return;
		}

		Instant after = Instant.now().minus(reconcileLookbackHours, ChronoUnit.HOURS);
		List<VerificationRequest> pending = requestRepository.findByProviderAndStatusAndSubmittedAtAfter(PROVIDER,
				VerificationRequestStatus.PENDING, after);

		for (VerificationRequest request : pending) {
			if (!notBlank(request.getProviderReference())) {
				continue;
			}
			try {
				String status = diditClient.fetchStatus(request.getProviderReference());
				if (status == null) {
					continue;
				}
				applyStatus(request, status, null, Instant.now());
				requestRepository.save(request);
				moderationAuditService.record(ACTOR, "VERIFICATION_PROVIDER_RECONCILED", "VERIFICATION",
						String.valueOf(request.getId()), status);
			} catch (RuntimeException exception) {
				log.warn("Could not reconcile verification {}: {}", request.getId(), exception.getMessage());
			}
		}
	}

	/**
	 * Cierra solicitudes que llevan demasiado tiempo pendientes. Antes de
	 * expirar una de Didit se intenta una última consulta.
	 */
	@Scheduled(cron = "0 15 * * * *")
	@Transactional
	public void expireStaleRequests() {
		if (!schedulerEnabled) {
			return;
		}

		Instant before = Instant.now().minus(expiryHours, ChronoUnit.HOURS);
		List<VerificationRequest> stale = requestRepository
				.findByStatusAndSubmittedAtBefore(VerificationRequestStatus.PENDING, before);

		for (VerificationRequest request : stale) {
			if (PROVIDER.equals(request.getProvider()) && notBlank(request.getProviderReference())) {
				try {
					String status = diditClient.fetchStatus(request.getProviderReference());
					if (status != null) {
						applyStatus(request, status, null, Instant.now());
						requestRepository.save(request);
						continue;
					}
				} catch (RuntimeException exception) {
					log.warn("Could not check verification {} before expiring: {}", request.getId(),
							exception.getMessage());
				}
			}

			request.setStatus(VerificationRequestStatus.EXPIRED);
			request.setReviewedAt(Instant.now());
			request.setReviewedBy("system");
			requestRepository.save(request);
			moderationAuditService.record("system", "VERIFICATION_EXPIRED", "VERIFICATION",
					String.valueOf(request.getId()), null);
		}
	}

	private boolean applyStatus(VerificationRequest request, String status, String eventId, Instant eventAt) {
		if (request == null || !request.isPending()) {
			return false;
		}
		if (eventId != null && requestRepository.existsByProviderEventId(eventId)) {
			return false;
		}

		if (eventId != null) {
			request.setProviderEventId(eventId);
		}
		if (eventAt != null) {
			request.setProviderEventAt(eventAt);
		}

		switch (status == null ? "" : status) {
			case "Approved" -> approve(request);
			case "Declined" -> reject(request);
			case "Expired", "Kyc Expired", "Abandoned" -> expire(request);
			case "In Review" -> request.setEscalated(true);
			default -> {
				// In Progress, Not Started, Resubmitted, Awaiting User: sigue pendiente.
			}
		}

		return true;
	}

	private VerificationRequest findRequest(JsonNode payload) {
		String sessionId = text(payload, "session_id");
		if (sessionId != null) {
			var byReference = requestRepository.findByProviderReference(sessionId);
			if (byReference.isPresent()) {
				return byReference.get();
			}
		}

		String vendorData = text(payload, "vendor_data");
		if (vendorData != null && vendorData.startsWith("verification-")) {
			try {
				Long id = Long.valueOf(vendorData.substring("verification-".length()));
				return requestRepository.findById(id).orElse(null);
			} catch (NumberFormatException exception) {
				return null;
			}
		}

		return null;
	}

	private void approve(VerificationRequest request) {
		request.setStatus(VerificationRequestStatus.APPROVED);
		request.setReviewedAt(Instant.now());
		request.setReviewedBy(ACTOR);
		request.setAgeVerified(true);
		funnelService.recordOnce(FunnelService.AGE_CHECK_PASSED,
				request.getAccount() == null ? null : request.getAccount().getIdAccount(),
				request.getProfile() == null ? null : request.getProfile().getId());

		if (request.getLevel() == VerificationLevel.ACCOUNT && request.getAccount() != null) {
			Account account = request.getAccount();
			if (account.getType() == com.webapplication.ss_app.dtos.enums.AccountType.INDEPENDENT) {
				for (Profile profile : profileRepository.findByAccountIdWithPhotos(account.getIdAccount())) {
					profile.setVerificationStatus(VerificationStatus.VERIFIED);
					profile.setVerificationLevel(
							com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.IDENTITY_VERIFIED);
					markVerified(profile);
					profileRepository.save(profile);
				}
			}
		}

		if (request.getLevel() == VerificationLevel.PROFILE && request.getProfile() != null) {
			Profile profile = request.getProfile();
			profile.setVerificationStatus(VerificationStatus.VERIFIED);
			profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.IDENTITY_VERIFIED);
			markVerified(profile);
			profileRepository.save(profile);
		}
	}

	private void markVerified(Profile profile) {
		Instant now = Instant.now();
		if (profile.getAgeVerifiedAt() == null) {
			profile.setAgeVerifiedAt(now);
		}
		profile.setIdentityVerifiedAt(now);
	}

	private void reject(VerificationRequest request) {
		request.setStatus(VerificationRequestStatus.REJECTED);
		request.setReviewedAt(Instant.now());
		request.setReviewedBy(ACTOR);
		request.setRejectionReason("Rejected by Didit");

		if (request.getLevel() == VerificationLevel.PROFILE && request.getProfile() != null) {
			Profile profile = request.getProfile();
			if (profile.getVerificationStatus() != VerificationStatus.VERIFIED) {
				profile.setVerificationStatus(VerificationStatus.REJECTED);
				profile.setVerificationLevel(
						com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE);
				profileRepository.save(profile);
				adService.pauseAllForProfile(profile.getId());
			}
		}
	}

	private void expire(VerificationRequest request) {
		request.setStatus(VerificationRequestStatus.EXPIRED);
		request.setReviewedAt(Instant.now());
		request.setReviewedBy(ACTOR);
	}

	private VerificationDto toDto(VerificationRequest request) {
		Profile profile = request.getProfile();
		Account account = request.getAccount();

		return VerificationDto.builder()
				.id(request.getId())
				.level(request.getLevel().name())
				.status(request.getStatus().name())
				.provider(request.getProvider())
				.ageVerified(request.isAgeVerified())
				.documentType(request.getDocumentType() == null ? null : request.getDocumentType().name())
				.profileId(profile == null ? null : profile.getId())
				.profileName(profile == null ? null : profile.getProfileName())
				.accountName(account == null ? null : account.getUserName())
				.accountEmail(account == null || account.getOwner() == null ? null : account.getOwner().getEmail())
				.submittedAt(request.getSubmittedAt())
				.reviewedAt(request.getReviewedAt())
				.reviewedBy(request.getReviewedBy())
				.rejectionReason(request.getRejectionReason())
				.escalated(request.isEscalated())
				.escalatedAt(request.getEscalatedAt())
				.escalatedBy(request.getEscalatedBy())
				.escalationReason(request.getEscalationReason())
				.build();
	}

	private String callbackUrl() {
		if (configuredCallbackUrl != null && !configuredCallbackUrl.isBlank()) {
			return configuredCallbackUrl.trim();
		}

		String base = frontendUrl == null ? "" : frontendUrl.trim();
		while (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}

		if (!base.startsWith("https://")) {
			return null;
		}
		return base + "/panel/verification?didit=return";
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}

	private Profile findOwnedProfile(User user, Long profileId) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

		if (!profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}
		return profile;
	}

	private String text(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return value == null || value.isNull() ? null : value.asText();
	}

	private Instant epoch(JsonNode node, String field) {
		JsonNode value = node.get(field);
		if (value == null || !value.isNumber()) {
			return null;
		}
		return Instant.ofEpochSecond(value.asLong());
	}

	private boolean notBlank(String value) {
		return value != null && !value.isBlank();
	}
}
