package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.response.ModerationTakedownDto;
import com.webapplication.ss_app.dtos.response.UserNotificationDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.ModerationTakedown;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.UserNotification;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ModerationTakedownRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserNotificationRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ModerationTakedownService {

	private final ModerationTakedownRepository takedownRepository;
	private final ProfileRepository profileRepository;
	private final AdRepository adRepository;
	private final UserNotificationRepository notificationRepository;
	private final ModerationAuditService moderationAuditService;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Transactional
	public ModerationTakedownDto recordProfileTakedown(Profile profile, String internalNote, String userReason,
			String actor) {
		ModerationTakedown takedown = new ModerationTakedown();
		takedown.setEntityType("PROFILE");
		takedown.setEntityId(profile.getId());
		takedown.setAccountId(profile.getAccount() == null ? null : profile.getAccount().getIdAccount());
		takedown.setAction("HIDE");
		takedown.setPreviousStatus(profile.getStatus() == null ? ProfileStatus.DRAFT.name() : profile.getStatus().name());
		takedown.setInternalNote(trimToNull(internalNote));
		takedown.setUserReason(trimToNull(userReason == null ? internalNote : userReason));
		takedown.setActor(actor);
		takedown.setSnapshotJson(snapshot(profile));
		takedownRepository.save(takedown);
		pauseActiveAds(profile.getId());
		moderationAuditService.record(actor, "PROFILE_TAKEDOWN", "PROFILE",
				String.valueOf(profile.getId()), "takedown=" + takedown.getId());
		notify(takedown.getAccountId(), "MODERATION_TAKEDOWN", "Tu publicación fue dada de baja",
				"Tu perfil o anuncio fue retirado del directorio público.",
				takedown.getUserReason(), "PROFILE", profile.getId(), "/panel/anuncios", actor);
		return toDto(takedown);
	}

	@Transactional(readOnly = true)
	public List<ModerationTakedownDto> list() {
		return takedownRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
	}

	@Transactional
	public ModerationTakedownDto restore(Long id, String actor) {
		ModerationTakedown takedown = takedownRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Baja no encontrada: " + id));
		if (takedown.getRestoredAt() != null) {
			throw new BusinessRuleException("Esta baja ya fue restaurada");
		}
		if ("PROFILE".equals(takedown.getEntityType())) {
			Profile profile = profileRepository.findById(takedown.getEntityId())
					.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado: " + takedown.getEntityId()));
			ProfileStatus previous;
			try {
				previous = ProfileStatus.valueOf(takedown.getPreviousStatus());
			} catch (Exception exception) {
				previous = ProfileStatus.ACTIVE;
			}
			restoreAdsFromSnapshot(takedown.getSnapshotJson());
			profile.setStatus(previous);
			profileRepository.save(profile);
			notify(takedown.getAccountId(), "MODERATION_RESTORED", "Tu publicación fue restaurada",
					"Tu perfil o anuncio vuelve a estar disponible según su estado anterior.",
					null, "PROFILE", profile.getId(), "/panel/anuncios", actor);
		}
		takedown.setRestoredAt(Instant.now());
		takedown.setRestoredBy(actor);
		takedownRepository.save(takedown);
		moderationAuditService.record(actor, "TAKEDOWN_RESTORED", "PROFILE",
				String.valueOf(takedown.getEntityId()), "takedown=" + id);
		return toDto(takedown);
	}

	@Transactional(readOnly = true)
	public List<UserNotificationDto> unreadNotifications(Long accountId) {
		return notificationRepository.findByAccountIdAndReadAtIsNullOrderByCreatedAtDesc(accountId).stream()
				.map(this::toNotificationDto).toList();
	}

	@Transactional
	public void markNotificationRead(Long id, Long accountId) {
		UserNotification notification = notificationRepository.findByIdAndAccountId(id, accountId)
				.orElseThrow(() -> new ResourceNotFoundException("Notificación no encontrada: " + id));
		if (notification.getReadAt() == null) {
			notification.setReadAt(Instant.now());
			notificationRepository.save(notification);
		}
	}

	private void notify(Long accountId, String type, String title, String message, String reason,
			String entityType, Long entityId, String actionUrl, String actor) {
		if (accountId == null) {
			return;
		}
		UserNotification notification = new UserNotification();
		notification.setAccountId(accountId);
		notification.setType(type);
		notification.setTitle(title);
		notification.setMessage(message);
		notification.setReason(reason);
		notification.setEntityType(entityType);
		notification.setEntityId(entityId);
		notification.setActionUrl(actionUrl);
		notification.setCreatedBy(actor);
		notificationRepository.save(notification);
	}

	private String snapshot(Profile profile) {
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("profileId", profile.getId());
		data.put("profileName", profile.getProfileName());
		data.put("status", profile.getStatus() == null ? null : profile.getStatus().name());
		data.put("country", profile.getCountry());
		data.put("nationality", profile.getNationality());
		data.put("verificationLevel", profile.getVerificationLevel() == null ? null
				: profile.getVerificationLevel().name());
		List<Map<String, Object>> ads = new ArrayList<>();
		for (Ad ad : adRepository.findByProfile_IdOrderByUpdatedAtDesc(profile.getId())) {
			Map<String, Object> item = new LinkedHashMap<>();
			item.put("id", ad.getId());
			item.put("title", ad.getTitle());
			item.put("slug", ad.getSlug());
			item.put("status", ad.getStatus() == null ? null : ad.getStatus().name());
			item.put("city", ad.getCity());
			item.put("zoneSlug", ad.getZoneSlug());
			item.put("priceFrom", ad.getPriceFrom());
			item.put("summary", ad.getSummary());
			ads.add(item);
		}
		data.put("ads", ads);
		try {
			return objectMapper.writeValueAsString(data);
		} catch (Exception exception) {
			return "{}";
		}
	}

	private void pauseActiveAds(Long profileId) {
		List<Ad> active = adRepository.findByProfile_IdAndStatus(profileId, AdStatus.ACTIVE);
		if (active.isEmpty()) {
			return;
		}
		for (Ad ad : active) {
			ad.setStatus(AdStatus.PAUSED);
		}
		adRepository.saveAll(active);
	}

	private void restoreAdsFromSnapshot(String snapshotJson) {
		if (snapshotJson == null || snapshotJson.isBlank()) {
			return;
		}
		try {
			JsonNode ads = objectMapper.readTree(snapshotJson).get("ads");
			if (ads == null || !ads.isArray()) {
				return;
			}
			for (JsonNode item : ads) {
				if (!"ACTIVE".equals(item.path("status").asText())) {
					continue;
				}
				long adId = item.path("id").asLong(0);
				if (adId <= 0) {
					continue;
				}
				adRepository.findById(adId).ifPresent(ad -> {
					if (ad.getStatus() == AdStatus.PAUSED) {
						ad.setStatus(AdStatus.ACTIVE);
						adRepository.save(ad);
					}
				});
			}
		} catch (Exception ignored) {
			// Snapshot ilegible: se conserva el estado actual de los anuncios.
		}
	}

	private String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private ModerationTakedownDto toDto(ModerationTakedown t) {
		return ModerationTakedownDto.builder().id(t.getId()).entityType(t.getEntityType())
				.entityId(t.getEntityId()).accountId(t.getAccountId()).action(t.getAction())
				.previousStatus(t.getPreviousStatus()).snapshotJson(t.getSnapshotJson())
				.internalNote(t.getInternalNote()).userReason(t.getUserReason()).actor(t.getActor())
				.createdAt(t.getCreatedAt()).restoredAt(t.getRestoredAt()).restoredBy(t.getRestoredBy()).build();
	}

	private UserNotificationDto toNotificationDto(UserNotification n) {
		return UserNotificationDto.builder().id(n.getId()).type(n.getType()).title(n.getTitle())
				.message(n.getMessage()).reason(n.getReason()).entityType(n.getEntityType())
				.entityId(n.getEntityId()).actionUrl(n.getActionUrl()).createdAt(n.getCreatedAt())
				.readAt(n.getReadAt()).build();
	}
}
