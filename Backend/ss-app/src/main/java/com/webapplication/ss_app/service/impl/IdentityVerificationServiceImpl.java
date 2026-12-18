package com.webapplication.ss_app.service.impl;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ConsentStatus;
import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationDocumentKind;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.VerificationAppealDto;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.dtos.response.VerificationDocumentDto;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.dtos.response.VerificationOverviewDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileConsent;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.VerificationAppeal;
import com.webapplication.ss_app.entity.VerificationDocument;
import com.webapplication.ss_app.entity.VerificationRequest;
import com.webapplication.ss_app.entity.VerifiedIdentity;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileConsentRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationAppealRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationRequestRepository;
import com.webapplication.ss_app.repositories.interfaz.VerifiedIdentityRepository;
import com.webapplication.ss_app.service.interfaz.IdentityVerificationService;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;
import com.webapplication.ss_app.util.ImageRules;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class IdentityVerificationServiceImpl implements IdentityVerificationService {

	private static final int MIN_AGE = 18;

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final AccountRepository accountRepository;

	private final VerifiedIdentityRepository identityRepository;

	private final VerificationRequestRepository requestRepository;

	private final ProfileConsentRepository consentRepository;

	private final VerificationDocumentStorage storage;

	private final ModerationAuditService moderationAuditService;

	private final VerificationRoutingService routingService;

	private final VerificationAppealRepository appealRepository;

	private final FunnelService funnelService;

	private final AdService adService;

	private final SiteConfigService siteConfigService;

	@Value("${app.retention.verification-document-days:30}")
	private long documentRetentionDays;

	@Value("${app.verification.documents-enabled:false}")
	private boolean documentsEnabled;

	@Value("${app.support.whatsapp:}")
	private String supportWhatsapp;

	@Override
	@Transactional(readOnly = true)
	public VerificationOverviewDto getMyOverview(String email) {
		User user = findUser(email);
		Account account = user.getAccount();

		List<VerificationRequest> requests = requestRepository
				.findByAccount_IdAccountOrderBySubmittedAtDesc(account.getIdAccount());

		int pending = (int) requests.stream().filter(VerificationRequest::isPending).count();
		boolean accountVerified = account.getIdentity() != null
				|| requestRepository.existsByAccount_IdAccountAndLevelAndStatus(account.getIdAccount(),
						VerificationLevel.ACCOUNT, VerificationRequestStatus.APPROVED);
		List<Long> verifiedProfileIds = profileRepository.findByAccountIdWithPhotos(account.getIdAccount()).stream()
				.filter(profile -> profile.getVerificationLevel() != null
						&& profile.getVerificationLevel() != com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE)
				.map(Profile::getId)
				.toList();

		return VerificationOverviewDto.builder()
				.accountVerified(accountVerified)
				.profileVerificationAvailable(
						account.getType() == AccountType.AGENCY || account.getType() == AccountType.INDEPENDENT)
				.pendingCount(pending)
				.supportWhatsapp(siteConfigService.valueOr("support_whatsapp", supportWhatsapp))
				.verifiedProfileIds(verifiedProfileIds)
				.requests(requests.stream().map(request -> toDto(request, false)).toList())
				.build();
	}

	@Override
	@Transactional
	public VerificationDto submitAccountVerification(String email, IdentityDocumentType documentType,
			LocalDate birthDate, MultipartFile documentFront, MultipartFile documentBack, MultipartFile selfie) {
		requireDocumentFlowEnabled();
		User user = findUser(email);
		Account account = user.getAccount();

		if (account.getType() == AccountType.ADMIN || account.getType() == AccountType.MEMBER) {
			throw new BusinessRuleException("This account type cannot submit identity verification");
		}
		if (account.getIdentity() != null || requestRepository.existsByAccount_IdAccountAndLevelAndStatus(
				account.getIdAccount(), VerificationLevel.ACCOUNT, VerificationRequestStatus.APPROVED)) {
			throw new BusinessRuleException("This account is already verified");
		}
		if (requestRepository.existsByAccount_IdAccountAndLevelAndStatus(account.getIdAccount(),
				VerificationLevel.ACCOUNT, VerificationRequestStatus.PENDING)) {
			throw new BusinessRuleException("A verification request is already pending for this account");
		}

		VerificationRequest request = createRequest(account, null, VerificationLevel.ACCOUNT, documentType, birthDate,
				documentFront, documentBack, selfie);

		moderationAuditService.record(email, "VERIFICATION_SUBMITTED", "VERIFICATION",
				String.valueOf(request.getId()), "ACCOUNT");

		return toDto(request, true);
	}

	@Override
	@Transactional
	public VerificationDto submitProfileVerification(String email, Long profileId, String consentVersion,
			IdentityDocumentType documentType, LocalDate birthDate, MultipartFile documentFront,
			MultipartFile documentBack, MultipartFile selfie) {
		requireDocumentFlowEnabled();
		User user = findUser(email);
		Profile profile = findOwnedProfile(user, profileId);

		if ((profile.getOwnerIdentity() != null && profile.getVerificationStatus() == VerificationStatus.VERIFIED)
				|| (profile.getVerificationLevel() != null
						&& profile.getVerificationLevel() != com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE)) {
			throw new BusinessRuleException("This profile is already verified");
		}
		if (requestRepository.existsByProfile_IdAndLevelAndStatus(profileId, VerificationLevel.PROFILE,
				VerificationRequestStatus.PENDING)) {
			throw new BusinessRuleException("A verification request is already pending for this profile");
		}

		VerificationRequest request = createRequest(user.getAccount(), profile, VerificationLevel.PROFILE,
				documentType, birthDate, documentFront, documentBack, selfie);

		ProfileConsent consent = new ProfileConsent();
		consent.setProfile(profile);
		consent.setStatus(ConsentStatus.ACCEPTED);
		consent.setConsentVersion(isBlank(consentVersion)
				? siteConfigService.valueOr("verification_consent_version", "v1")
				: consentVersion.trim());
		consent.setAcceptedAt(Instant.now());
		consentRepository.save(consent);

		moderationAuditService.record(email, "VERIFICATION_SUBMITTED", "VERIFICATION",
				String.valueOf(request.getId()), "PROFILE " + profileId);

		return toDto(request, true);
	}

	@Override
	@Transactional
	public void revokeConsent(String email, Long profileId) {
		User user = findUser(email);
		Profile profile = findOwnedProfile(user, profileId);

		ProfileConsent consent = consentRepository.findFirstByProfile_IdOrderByCreatedAtDesc(profileId)
				.orElseThrow(() -> new BusinessRuleException("This profile has no recorded consent"));

		if (consent.getStatus() == ConsentStatus.REVOKED) {
			throw new BusinessRuleException("Consent is already revoked");
		}

		consent.setStatus(ConsentStatus.REVOKED);
		consent.setRevokedAt(Instant.now());
		consentRepository.save(consent);

		profile.setVerificationStatus(VerificationStatus.PENDING);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.NONE);
		profile.setAgeVerifiedAt(null);
		profile.setIdentityVerifiedAt(null);
		if (profile.getStatus() == ProfileStatus.ACTIVE) {
			profile.setStatus(ProfileStatus.PAUSED);
		}
		profileRepository.save(profile);
		adService.pauseAllForProfile(profileId);

		moderationAuditService.record(email, "CONSENT_REVOKED", "PROFILE", String.valueOf(profileId), null);
	}

	@Override
	@Transactional
	public VerificationAppealDto submitAppeal(String email, Long requestId, String reason) {
		User user = findUser(email);
		VerificationRequest request = findRequest(requestId);

		if (!request.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Verification request not found: " + requestId);
		}
		if (request.getStatus() != VerificationRequestStatus.REJECTED) {
			throw new BusinessRuleException("Only rejected verification requests can be appealed");
		}
		if (isBlank(reason)) {
			throw new BusinessRuleException("Appeal reason is required");
		}
		if (appealRepository.existsByRequestIdAndStatus(requestId, "PENDING")) {
			throw new BusinessRuleException("This verification request already has a pending appeal");
		}

		VerificationAppeal appeal = new VerificationAppeal();
		appeal.setRequestId(requestId);
		appeal.setAccountId(user.getAccount().getIdAccount());
		appeal.setReason(reason.trim());
		appeal.setStatus("PENDING");
		appealRepository.save(appeal);

		moderationAuditService.record(email, "VERIFICATION_APPEAL_SUBMITTED", "VERIFICATION",
				String.valueOf(requestId), appeal.getReason());

		return toAppealDto(appeal);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<VerificationDto> listForAdmin(VerificationRequestStatus status, VerificationLevel level,
			Boolean escalated, String search, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		String pattern = "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";

		return requestRepository
				.findForAdmin(status, level, escalated, pattern, PageRequest.of(safePage, safeSize))
				.map(request -> toDto(request, false));
	}

	@Override
	@Transactional(readOnly = true)
	public VerificationDto getForAdmin(Long id) {
		return toDto(findRequest(id), true);
	}

	@Override
	@Transactional(readOnly = true)
	public VerificationDocumentContent downloadDocument(Long requestId, Long documentId) {
		VerificationRequest request = findRequest(requestId);

		VerificationDocument document = request.getDocuments().stream()
				.filter(candidate -> Objects.equals(candidate.getId(), documentId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Document not found: " + documentId));

		return new VerificationDocumentContent(storage.read(document.getStorageKey()), document.getContentType());
	}

	@Override
	@Transactional
	public VerificationDto escalate(Long id, String reason, String escalatedBy) {
		VerificationRequest request = findRequest(id);
		if (!request.isPending()) {
			throw new BusinessRuleException("This verification request is already resolved");
		}

		request.setEscalated(true);
		request.setEscalatedAt(Instant.now());
		request.setEscalatedBy(escalatedBy);
		request.setEscalationReason(isBlank(reason) ? null : reason.trim());
		requestRepository.save(request);

		moderationAuditService.record(escalatedBy, "VERIFICATION_ESCALATED", "VERIFICATION", String.valueOf(id),
				isBlank(reason) ? null : reason.trim());

		return toDto(request, true);
	}

	@Override
	@Transactional
	public VerificationDto decide(Long id, VerificationRequestStatus status, String reason, String reviewedBy) {
		if (status != VerificationRequestStatus.APPROVED && status != VerificationRequestStatus.REJECTED) {
			throw new BusinessRuleException("Verification decision must be APPROVED or REJECTED");
		}

		VerificationRequest request = findRequest(id);
		if (!request.isPending()) {
			throw new BusinessRuleException("This verification request is already resolved");
		}

		if (status == VerificationRequestStatus.APPROVED) {
			approve(request);
		} else {
			reject(request, reason);
		}

		request.setStatus(status);
		request.setReviewedAt(Instant.now());
		request.setReviewedBy(reviewedBy);
		requestRepository.save(request);

		moderationAuditService.record(reviewedBy, "VERIFICATION_DECISION", "VERIFICATION", String.valueOf(id),
				status + (isBlank(reason) ? "" : ": " + reason.trim()));

		return toDto(request, true);
	}

	private void approve(VerificationRequest request) {
		VerifiedIdentity identity = resolveIdentity(request);

		request.setAgeVerified(true);
		funnelService.recordOnce(FunnelService.AGE_CHECK_PASSED,
				request.getAccount() == null ? null : request.getAccount().getIdAccount(),
				request.getProfile() == null ? null : request.getProfile().getId());

		if (request.getLevel() == VerificationLevel.ACCOUNT) {
			Account account = request.getAccount();
			if (accountRepository.existsByIdentity_Id(identity.getId())) {
				throw new BusinessRuleException("This identity is already verified on another account");
			}
			account.setIdentity(identity);
			request.setIdentity(identity);
			accountRepository.save(account);

			if (account.getType() == AccountType.INDEPENDENT) {
				for (Profile ownedProfile : profileRepository
						.findByAccountIdWithPhotos(account.getIdAccount())) {
					ownedProfile.setVerificationStatus(VerificationStatus.VERIFIED);
					ownedProfile.setVerificationLevel(
							com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.IDENTITY_VERIFIED);
					ownedProfile.setOwnerIdentity(identity);
					markVerified(ownedProfile);
					profileRepository.save(ownedProfile);
				}
			}
			return;
		}

		Profile profile = request.getProfile();
		if (profile == null) {
			throw new BusinessRuleException("Profile verification request has no profile");
		}
		profile.setOwnerIdentity(identity);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.IDENTITY_VERIFIED);
		markVerified(profile);
		profileRepository.save(profile);

		ProfileConsent consent = consentRepository.findFirstByProfile_IdOrderByCreatedAtDesc(profile.getId())
				.orElseGet(() -> {
					ProfileConsent created = new ProfileConsent();
					created.setProfile(profile);
					created.setConsentVersion(siteConfigService.valueOr("verification_consent_version", "v1"));
					created.setAcceptedAt(Instant.now());
					return created;
				});
		consent.setIdentity(identity);
		consent.setStatus(ConsentStatus.ACCEPTED);
		consentRepository.save(consent);

		request.setIdentity(identity);
	}

	private void markVerified(Profile profile) {
		Instant now = Instant.now();
		if (profile.getAgeVerifiedAt() == null) {
			profile.setAgeVerifiedAt(now);
		}
		profile.setIdentityVerifiedAt(now);
	}

	private void reject(VerificationRequest request, String reason) {
		request.setRejectionReason(isBlank(reason) ? null : reason.trim());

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

	private VerifiedIdentity resolveIdentity(VerificationRequest request) {
		String hash = request.getDocumentHash();
		if (isBlank(hash) || request.getDocumentType() == null || request.getBirthDate() == null) {
			throw new BusinessRuleException("Verification request is missing identity data");
		}

		return identityRepository.findByDocumentHash(hash).map(existing -> {
			if (existing.getDocumentType() != request.getDocumentType()
					|| !existing.getBirthDate().equals(request.getBirthDate())) {
				throw new BusinessRuleException("This document is already registered with different data");
			}
			return existing;
		}).orElseGet(() -> {
			VerifiedIdentity identity = new VerifiedIdentity();
			identity.setDocumentType(request.getDocumentType());
			identity.setDocumentHash(hash);
			identity.setBirthDate(request.getBirthDate());
			return identityRepository.save(identity);
		});
	}

	private VerificationRequest createRequest(Account account, Profile profile, VerificationLevel level,
			IdentityDocumentType documentType, LocalDate birthDate, MultipartFile documentFront,
			MultipartFile documentBack, MultipartFile selfie) {
		if (documentType == null) {
			throw new BusinessRuleException("Document type is required");
		}
		validateAdult(birthDate);
		ImageRules.validate(documentFront);
		ImageRules.validate(selfie);
		if (documentBack != null && !documentBack.isEmpty()) {
			ImageRules.validate(documentBack);
		}

		VerificationRequest request = new VerificationRequest();
		request.setAccount(account);
		request.setProfile(profile);
		request.setLevel(level);
		request.setStatus(VerificationRequestStatus.PENDING);
		request.setDocumentType(documentType);
		request.setBirthDate(birthDate);
		request.setDocumentHash(hash(documentFront));
		request.setProvider(routingService.resolveProvider(requestRepository.countByStatus(VerificationRequestStatus.PENDING)));

		Instant purgeAfter = Instant.now().plus(documentRetentionDays, ChronoUnit.DAYS);
		String prefix = profile == null ? "account-" + account.getIdAccount() : "profile-" + profile.getId();

		List<VerificationDocument> documents = new ArrayList<>();
		documents.add(buildDocument(request, VerificationDocumentKind.DOCUMENT_FRONT, documentFront, prefix,
				purgeAfter));
		if (documentBack != null && !documentBack.isEmpty()) {
			documents.add(buildDocument(request, VerificationDocumentKind.DOCUMENT_BACK, documentBack, prefix,
					purgeAfter));
		}
		documents.add(buildDocument(request, VerificationDocumentKind.SELFIE, selfie, prefix, purgeAfter));
		request.getDocuments().addAll(documents);

		return requestRepository.save(request);
	}

	private VerificationDocument buildDocument(VerificationRequest request, VerificationDocumentKind kind,
			MultipartFile file, String prefix, Instant purgeAfter) {
		VerificationDocument document = new VerificationDocument();
		document.setRequest(request);
		document.setKind(kind);
		document.setStorageKey(storage.store(file, prefix));
		document.setContentType(file.getContentType());
		document.setSizeBytes(file.getSize());
		document.setPurgeAfter(purgeAfter);
		return document;
	}

	private void validateAdult(LocalDate birthDate) {
		if (birthDate == null) {
			throw new BusinessRuleException("Birth date is required");
		}
		if (birthDate.isAfter(LocalDate.now())) {
			throw new BusinessRuleException("Birth date cannot be in the future");
		}
		if (birthDate.isAfter(LocalDate.now().minusYears(MIN_AGE))) {
			throw new BusinessRuleException("You must be at least 18 years old to publish on this platform");
		}
	}

	private String hash(MultipartFile file) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(file.getBytes()));
		} catch (IOException | NoSuchAlgorithmException exception) {
			throw new BusinessRuleException("Could not read the verification document");
		}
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

	private VerificationRequest findRequest(Long id) {
		return requestRepository.findByIdWithDetails(id)
				.orElseThrow(() -> new ResourceNotFoundException("Verification request not found: " + id));
	}

	private VerificationDto toDto(VerificationRequest request, boolean includeDocuments) {
		Account account = request.getAccount();
		Profile profile = request.getProfile();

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
				.appealStatus(appealRepository.findFirstByRequestIdOrderByCreatedAtDesc(request.getId())
						.map(VerificationAppeal::getStatus).orElse(null))
				.documents(includeDocuments ? request.getDocuments().stream().map(this::toDocumentDto).toList() : null)
				.build();
	}

	private VerificationAppealDto toAppealDto(VerificationAppeal appeal) {
		return VerificationAppealDto.builder()
				.id(appeal.getId())
				.requestId(appeal.getRequestId())
				.reason(appeal.getReason())
				.status(appeal.getStatus())
				.createdAt(appeal.getCreatedAt())
				.resolvedAt(appeal.getResolvedAt())
				.resolvedBy(appeal.getResolvedBy())
				.build();
	}

	private VerificationDocumentDto toDocumentDto(VerificationDocument document) {
		return VerificationDocumentDto.builder()
				.id(document.getId())
				.kind(document.getKind().name())
				.contentType(document.getContentType())
				.sizeBytes(document.getSizeBytes())
				.build();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private void requireDocumentFlowEnabled() {
		if (!documentsEnabled) {
			throw new BusinessRuleException(
					"Document verification is disabled. Use the Didit identity verification flow.");
		}
	}
}
