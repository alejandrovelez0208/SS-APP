package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.AdRequest;
import com.webapplication.ss_app.dtos.response.AdCompletionStepDto;
import com.webapplication.ss_app.dtos.response.AdResponseDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.AdSlugHistory;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.CatalogRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;
import com.webapplication.ss_app.util.AdCompleteness;
import com.webapplication.ss_app.util.Slugs;

import lombok.RequiredArgsConstructor;

/**
 * Modelo de anuncio (Bloque F): 1 perfil -> N anuncios.
 *
 * <p>
 * Implementa creacion/edicion, reglas de plan, 1 activo por zona, duplicados,
 * ciclo de vida y moderacion por anuncio. Los endpoints publicos se conectan en
 * la siguiente fase.
 */
@Service
@RequiredArgsConstructor
public class AdService {

	private final AdRepository adRepository;

	private final AdSlugHistoryRepository adSlugHistoryRepository;

	private final ProfileRepository profileRepository;

	private final UserRepository userRepository;

	private final CatalogRepository catalogRepository;

	private final ZoneRepository zoneRepository;

	private final SubscriptionService subscriptionService;

	@Value("${app.ads.max-drafts-per-account:10}")
	private int maxDraftsPerAccount;

	@Value("${app.ads.require-review:true}")
	private boolean requireReview;

	@Transactional(readOnly = true)
	public List<AdResponseDto> listByStatusForAdmin(AdStatus status) {
		return adRepository.findByStatusWithProfile(status).stream().map(this::toDto).toList();
	}

	@Transactional(readOnly = true)
	public List<AdResponseDto> listForAccount(String email) {
		User user = findUser(email);
		return adRepository.findByProfile_Account_IdAccountOrderByUpdatedAtDesc(
				user.getAccount().getIdAccount()).stream().map(this::toDto).toList();
	}

	@Transactional(readOnly = true)
	public List<AdResponseDto> listForProfile(String email, Long profileId) {
		User user = findUser(email);
		findOwnedProfile(user, profileId);
		return adRepository.findByProfile_IdOrderByUpdatedAtDesc(profileId).stream()
				.map(this::toDto).toList();
	}

	@Transactional(readOnly = true)
	public AdResponseDto getForAccount(String email, Long adId) {
		User user = findUser(email);
		Ad ad = findOwnedAd(user, adId).ad();
		return toDto(ad);
	}

	@Transactional(readOnly = true)
	public List<com.webapplication.ss_app.dtos.response.AdPhotoCandidateDto> photoCandidates(String email,
			Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		Ad ad = owned.ad();
		Profile profile = owned.profile();
		List<ProfilePhoto> photos = profile.getPhotos() == null ? List.of() : profile.getPhotos();
		Long coverId = ad.getCoverPhoto() == null ? null : ad.getCoverPhoto().getId();
		return photos.stream()
				.sorted(java.util.Comparator.comparing(ProfilePhoto::getSortOrder,
						java.util.Comparator.nullsLast(Integer::compareTo)))
				.map(photo -> com.webapplication.ss_app.dtos.response.AdPhotoCandidateDto.builder()
						.id(photo.getId())
						.url(photo.getUrl())
						.moderationStatus(photo.getModerationStatus().name())
						.rejectionReason(photo.getRejectionReason())
						.sortOrder(photo.getSortOrder() == null ? 0 : photo.getSortOrder())
						.cover(photo.getId().equals(coverId))
						.photosVerified(photo.isPhotosVerified())
						.build())
				.toList();
	}

	@Transactional
	public AdResponseDto createDraft(String email, Long profileId, AdRequest request) {
		User user = findUser(email);
		Profile profile = findOwnedProfile(user, profileId);
		requirePublicAlias(profile);
		ensureDraftLimit(user.getAccount().getIdAccount());

		String title = validateTitle(request.getTitle());
		Ad ad = new Ad();
		ad.setProfile(profile);
		ad.setTitle(title);
		ad.setSlug(uniqueSlug(title, null));
		ad.setStatus(AdStatus.DRAFT);
		applyFields(ad, profile, request);
		adRepository.save(ad);
		return toDto(ad);
	}

	@Transactional
	public AdResponseDto update(String email, Long adId, AdRequest request) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		Ad ad = owned.ad();
		Profile profile = owned.profile();
		AdStatus previousStatus = ad.getStatus();

		applyFields(ad, profile, request);
		if (previousStatus == AdStatus.ACTIVE) {
			validatePublicContent(ad);
			// Editar un anuncio activo solo vuelve a revision si la politica la exige
			// y el perfil no cumple las condiciones de auto-aprobacion. Con edad
			// verificada y fotos aprobadas el anuncio sigue ACTIVE (moderacion
			// posterior por reportes).
			if (requireReview && !canAutoApprove(ad, profile)) {
				ad.setStatus(AdStatus.PENDING_REVIEW);
			} else {
				ad.setStatus(AdStatus.ACTIVE);
			}
		} else if (previousStatus == AdStatus.REJECTED) {
			ad.setStatus(AdStatus.DRAFT);
			ad.setModerationReason(null);
		}
		adRepository.save(ad);
		syncProfileStatus(profile);
		return toDto(ad);
	}

	@Transactional
	public AdResponseDto publish(String email, Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		Ad ad = owned.ad();
		Profile profile = owned.profile();

		if (ad.getStatus() == AdStatus.ACTIVE) {
			return toDto(ad);
		}
		validatePublishable(ad, profile);
		boolean autoApprove = !requireReview || canAutoApprove(ad, profile);

		if (ad.getStatus() == AdStatus.PENDING_REVIEW) {
			// Anuncios que quedaron atascados en revision pueden activarse al
			// volver a pulsar "Publicar" si ya cumplen las condiciones.
			if (autoApprove) {
				ad.setStatus(AdStatus.ACTIVE);
				if (ad.getPublishedAt() == null) {
					ad.setPublishedAt(Instant.now());
				}
				ad.setModerationReason(null);
				adRepository.save(ad);
				syncProfileStatus(profile);
			}
			return toDto(ad);
		}
		if (ad.getStatus() == AdStatus.PAUSED) {
			ad.setStatus(AdStatus.ACTIVE);
			if (ad.getPublishedAt() == null) {
				ad.setPublishedAt(Instant.now());
			}
		} else if (!autoApprove) {
			ad.setStatus(AdStatus.PENDING_REVIEW);
			ad.setModerationReason(null);
		} else {
			ad.setStatus(AdStatus.ACTIVE);
			ad.setPublishedAt(Instant.now());
			ad.setModerationReason(null);
		}
		adRepository.save(ad);
		syncProfileStatus(profile);
		return toDto(ad);
	}

	/**
	 * Auto-aprobacion: con edad verificada y portada/fotos aprobadas la revision
	 * previa del anuncio es redundante. Solo se revisaria a mano cuando la
	 * politica lo exige y el perfil no cumple estas condiciones.
	 */
	private boolean canAutoApprove(Ad ad, Profile profile) {
		if (profile.getVerificationLevel() == null || !profile.getVerificationLevel().canPublish()) {
			return false;
		}
		if (ad.getCoverPhoto() == null || ad.getCoverPhoto().getModerationStatus() != ModerationStatus.APPROVED) {
			return false;
		}
		if (ad.getPhotos() == null) {
			return true;
		}
		return ad.getPhotos().stream()
				.allMatch(ap -> ap.getPhoto() != null
						&& ap.getPhoto().getModerationStatus() == ModerationStatus.APPROVED);
	}

	@Transactional
	public AdResponseDto pause(String email, Long adId) {
		User user = findUser(email);
		Ad ad = findOwnedAd(user, adId).ad();
		if (ad.getStatus() == AdStatus.PAUSED) {
			return toDto(ad);
		}
		if (ad.getStatus() != AdStatus.ACTIVE) {
			throw new BusinessRuleException("Solo se pueden pausar anuncios activos");
		}
		ad.setStatus(AdStatus.PAUSED);
		adRepository.save(ad);
		syncProfileStatus(ad.getProfile());
		return toDto(ad);
	}

	@Transactional
	public AdResponseDto resume(String email, Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		Ad ad = owned.ad();
		if (ad.getStatus() != AdStatus.PAUSED) {
			throw new BusinessRuleException("Solo se pueden reanudar anuncios pausados");
		}
		validatePublishable(ad, owned.profile());
		ad.setStatus(AdStatus.ACTIVE);
		if (ad.getPublishedAt() == null) {
			ad.setPublishedAt(Instant.now());
		}
		adRepository.save(ad);
		syncProfileStatus(owned.profile());
		return toDto(ad);
	}

	@Transactional
	public void delete(String email, Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		adRepository.delete(owned.ad());
		adRepository.flush();
		syncProfileStatus(owned.profile());
	}

	@Transactional
	public AdResponseDto duplicate(String email, Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		requirePublicAlias(owned.profile());
		ensureDraftLimit(user.getAccount().getIdAccount());
		Ad original = owned.ad();

		Ad copy = new Ad();
		copy.setProfile(original.getProfile());
		String title = truncateTitle(original.getTitle() + " (copia)");
		copy.setTitle(title);
		copy.setTitleEn(original.getTitleEn());
		copy.setSlug(uniqueSlug(title, null));
		copy.setStatus(AdStatus.DRAFT);
		copy.setCity(original.getCity());
		copy.setZoneSlug(original.getStatus() == AdStatus.ACTIVE ? null : original.getZoneSlug());
		copy.setSummary(original.getSummary());
		copy.setSummaryEn(original.getSummaryEn());
		copy.setDescription(original.getDescription());
		copy.setDescriptionEn(original.getDescriptionEn());
		copy.setPriceFrom(original.getPriceFrom());
		copy.setCurrency(original.getCurrency());
		copy.setAvailableAllDay(original.isAvailableAllDay());
		copy.setScheduleFrom(original.getScheduleFrom());
		copy.setScheduleTo(original.getScheduleTo());
		copy.setHairColor(original.getHairColor());
		copy.setHeightCm(original.getHeightCm());
		copy.setWeightKg(original.getWeightKg());
		copy.setOrientation(original.getOrientation());
		copy.setBustCm(original.getBustCm());
		copy.setWaistCm(original.getWaistCm());
		copy.setHipsCm(original.getHipsCm());
		copy.setCoverPhoto(original.getCoverPhoto());
		copy.setPublishedAt(null);
		copy.setModerationReason(null);
		copy.setServices(new HashSet<>(original.getServices()));
		copy.setModalities(new HashSet<>(original.getModalities()));
		for (AdPhoto source : original.getPhotos()) {
			AdPhoto photo = new AdPhoto();
			photo.setAd(copy);
			photo.setPhoto(source.getPhoto());
			photo.setSortOrder(source.getSortOrder());
			copy.getPhotos().add(photo);
		}
		adRepository.save(copy);
		return toDto(copy);
	}

	/**
	 * RF-38: boton explicito "Actualizar desde mi perfil". Copia solo los
	 * atributos fisicos por defecto; no cambia titulo, zona, tarifa ni estado.
	 */
	@Transactional
	public AdResponseDto refreshFromProfile(String email, Long adId) {
		User user = findUser(email);
		OwnedAd owned = findOwnedAd(user, adId);
		Ad ad = owned.ad();
		Profile profile = owned.profile();
		ad.setHairColor(profile.getHairColor());
		ad.setHeightCm(profile.getHeightCm());
		ad.setWeightKg(profile.getWeightKg());
		ad.setOrientation(profile.getOrientation());
		ad.setBustCm(profile.getBustCm());
		ad.setWaistCm(profile.getWaistCm());
		ad.setHipsCm(profile.getHipsCm());
		adRepository.save(ad);
		return toDto(ad);
	}

	@Transactional
	public AdResponseDto approve(Long adId) {
		Ad ad = adRepository.findById(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		if (ad.getStatus() != AdStatus.PENDING_REVIEW) {
			throw new BusinessRuleException("Solo se pueden aprobar anuncios en revisión");
		}
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(ad.getProfile().getId())
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado"));
		validatePublishable(ad, profile);
		ad.setStatus(AdStatus.ACTIVE);
		ad.setModerationReason(null);
		if (ad.getPublishedAt() == null) {
			ad.setPublishedAt(Instant.now());
		}
		adRepository.save(ad);
		syncProfileStatus(profile);
		return toDto(ad);
	}

	@Transactional
	public AdResponseDto reject(Long adId, String reason) {
		Ad ad = adRepository.findById(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		if (ad.getStatus() != AdStatus.PENDING_REVIEW) {
			throw new BusinessRuleException("Solo se pueden rechazar anuncios en revisión");
		}
		ad.setStatus(AdStatus.REJECTED);
		ad.setModerationReason(reason == null || reason.isBlank() ? "Rechazado por moderación" : reason.trim());
		adRepository.save(ad);
		syncProfileStatus(ad.getProfile());
		return toDto(ad);
	}

	@Transactional
	public int pauseAllForAccount(Long accountId) {
		List<Ad> active = adRepository.findByProfile_Account_IdAccountAndStatus(accountId, AdStatus.ACTIVE);
		for (Ad ad : active) {
			ad.setStatus(AdStatus.PAUSED);
		}
		adRepository.saveAll(active);
		adRepository.flush();
		active.stream().map(Ad::getProfile).distinct().forEach(this::syncProfileStatus);
		return active.size();
	}

	@Transactional
	public int pauseAllForProfile(Long profileId) {
		List<Ad> active = adRepository.findByProfile_IdAndStatus(profileId, AdStatus.ACTIVE);
		for (Ad ad : active) {
			ad.setStatus(AdStatus.PAUSED);
		}
		adRepository.saveAll(active);
		adRepository.flush();
		active.stream().map(Ad::getProfile).distinct().forEach(this::syncProfileStatus);
		return active.size();
	}

	private void requirePublicAlias(Profile profile) {
		if (profile == null || profile.getProfileName() == null || profile.getProfileName().isBlank()) {
			throw new BusinessRuleException("El perfil necesita un alias público antes de crear un anuncio");
		}
	}

	private void syncProfileStatus(Profile profile) {
		if (profile == null || profile.getId() == null) {
			return;
		}
		long activeAds = adRepository.countByProfile_IdAndStatus(profile.getId(), AdStatus.ACTIVE);
		if (activeAds > 0 && profile.getStatus() != ProfileStatus.ACTIVE) {
			profile.setStatus(ProfileStatus.ACTIVE);
			profileRepository.save(profile);
		} else if (activeAds == 0 && profile.getStatus() == ProfileStatus.ACTIVE) {
			profile.setStatus(ProfileStatus.DRAFT);
			profileRepository.save(profile);
		}
	}

	private void requireActiveZone(String zoneSlug) {
		if (zoneSlug == null || zoneSlug.isBlank()) {
			return;
		}
		if (zoneRepository.findBySlugAndActiveTrue(zoneSlug.trim()).isEmpty()) {
			throw new BusinessRuleException("La zona seleccionada no está disponible");
		}
	}

	private void validatePublicContent(Ad ad) {
		validateTitle(ad.getTitle());
		if (ad.getCity() == null || ad.getCity().isBlank() || ad.getZoneSlug() == null
				|| ad.getZoneSlug().isBlank()) {
			throw new BusinessRuleException("Selecciona una zona para publicar el anuncio");
		}
		requireActiveZone(ad.getZoneSlug());
		ProfilePhoto cover = ad.getCoverPhoto();
		if (cover == null) {
			throw new BusinessRuleException("El anuncio necesita una foto de portada aprobada");
		}
		if (cover.getModerationStatus() != ModerationStatus.APPROVED) {
			throw new BusinessRuleException("La foto de portada debe estar aprobada");
		}
	}

	private void validatePublishable(Ad ad, Profile profile) {
		validatePublicContent(ad);
		if (profile.getVerificationLevel() == null || !profile.getVerificationLevel().canPublish()) {
			throw new BusinessRuleException("Verifica tu edad antes de publicar este anuncio");
		}
		if (profile.getAccount() == null || profile.getAccount().getStatus() != AccountStatus.ACTIVE
				|| profile.getAccount().getOwner() == null || !profile.getAccount().getOwner().isEnabled()) {
			throw new BusinessRuleException("La cuenta no está activa para publicar anuncios");
		}

		Long accountId = profile.getAccount().getIdAccount();
		int limit = subscriptionService.maxProfilesFor(profile.getAccount());
		long active = adRepository.countByProfile_Account_IdAccountAndStatus(accountId, AdStatus.ACTIVE);
		if (active >= limit) {
			throw new BusinessRuleException("Tu plan permite hasta " + limit + " anuncios activos");
		}
		long sameZone = adRepository.countActiveSameZoneForProfile(profile.getId(), AdStatus.ACTIVE,
				ad.getCity(), ad.getZoneSlug(), ad.getId() == null ? -1L : ad.getId());
		if (sameZone > 0) {
			throw new BusinessRuleException("Ya tienes un anuncio activo en esta zona para este perfil");
		}
		ProfilePhoto cover = ad.getCoverPhoto();
		long duplicateCover = adRepository.countActiveSameCoverAndZoneForAccount(accountId, AdStatus.ACTIVE,
				cover.getId(), ad.getCity(), ad.getZoneSlug(), ad.getId() == null ? -1L : ad.getId());
		if (duplicateCover > 0) {
			throw new BusinessRuleException("Ya existe un anuncio activo con la misma portada y zona");
		}
	}

	private void applyFields(Ad ad, Profile profile, AdRequest request) {
		if (request.getTitle() != null && (ad.getId() == null || !request.getTitle().trim().equals(ad.getTitle()))) {
			String title = validateTitle(request.getTitle());
			String oldSlug = ad.getSlug();
			String newSlug = uniqueSlug(title, ad.getId());
			if (oldSlug != null && !oldSlug.isBlank() && !oldSlug.equals(newSlug)) {
				AdSlugHistory history = new AdSlugHistory();
				history.setProfileId(profile.getId());
				history.setAdId(ad.getId());
				history.setOldSlug(oldSlug);
				adSlugHistoryRepository.save(history);
			}
			ad.setTitle(title);
			ad.setSlug(newSlug);
		}
		if (request.getCity() != null) {
			ad.setCity(request.getCity().trim());
		} else if (ad.getCity() == null && ad.getId() == null) {
			// RF-38: si no viene ciudad, referencia del ultimo anuncio del perfil.
			adRepository.findByProfile_IdOrderByUpdatedAtDesc(profile.getId()).stream()
					.map(Ad::getCity).filter(city -> city != null && !city.isBlank()).findFirst()
					.ifPresent(ad::setCity);
		}
		if (request.getZoneSlug() != null) {
			requireActiveZone(request.getZoneSlug());
			ad.setZoneSlug(request.getZoneSlug().trim());
		}
		if (request.getSummary() != null) {
			ad.setSummary(request.getSummary().trim());
		}
		if (request.getDescription() != null) {
			ad.setDescription(request.getDescription().trim());
		}
		if (request.getPriceFrom() != null) {
			ad.setPriceFrom(request.getPriceFrom());
		}
		if (request.getCurrency() != null && !request.getCurrency().isBlank()) {
			ad.setCurrency(request.getCurrency().trim().toUpperCase());
		}
		if (request.getAvailableAllDay() != null) {
			ad.setAvailableAllDay(request.getAvailableAllDay());
		}
		if (request.getScheduleFrom() != null) {
			ad.setScheduleFrom(request.getScheduleFrom());
		}
		if (request.getScheduleTo() != null) {
			ad.setScheduleTo(request.getScheduleTo());
		}

		Map<Long, ProfilePhoto> photosById = profile.getPhotos() == null ? Map.of()
				: profile.getPhotos().stream()
						.collect(Collectors.toMap(ProfilePhoto::getId, Function.identity(), (a, b) -> a));

		if (request.getPhotoIds() != null) {
			// Deduplica preservando orden y reconcilia en sitio. No se hace
			// clear()+add porque Hibernate ejecuta los INSERT antes que los DELETE
			// de los huérfanos y se viola uk_ad_photo (ad_id, photo_id).
			Set<Long> desiredIds = new LinkedHashSet<>(request.getPhotoIds());

			ad.getPhotos().removeIf(adPhoto -> !desiredIds.contains(adPhoto.getPhoto().getId()));

			Map<Long, AdPhoto> currentByPhotoId = ad.getPhotos().stream()
					.collect(Collectors.toMap(ap -> ap.getPhoto().getId(), Function.identity(), (a, b) -> a));

			int order = 0;
			for (Long photoId : desiredIds) {
				ProfilePhoto photo = photosById.get(photoId);
				if (photo == null) {
					throw new BusinessRuleException("La foto no pertenece al perfil");
				}
				if (photo.getModerationStatus() != ModerationStatus.APPROVED) {
					throw new BusinessRuleException("Solo se pueden usar fotos aprobadas");
				}
				AdPhoto adPhoto = currentByPhotoId.get(photoId);
				if (adPhoto == null) {
					adPhoto = new AdPhoto();
					adPhoto.setAd(ad);
					adPhoto.setPhoto(photo);
					ad.getPhotos().add(adPhoto);
				}
				adPhoto.setSortOrder(order++);
			}
		}
		if (request.getCoverPhotoId() != null) {
			ProfilePhoto cover = photosById.get(request.getCoverPhotoId());
			if (cover == null) {
				throw new BusinessRuleException("La foto de portada no pertenece al perfil");
			}
			if (cover.getModerationStatus() != ModerationStatus.APPROVED) {
				throw new BusinessRuleException("La foto de portada debe estar aprobada");
			}
			ad.setCoverPhoto(cover);
		} else if (ad.getCoverPhoto() == null && !ad.getPhotos().isEmpty()) {
			ad.setCoverPhoto(ad.getPhotos().get(0).getPhoto());
		}
		if (request.getServiceIds() != null) {
			ad.setServices(resolveCatalogs(request.getServiceIds(), CatalogType.SERVICE, "servicios"));
		}
		if (request.getModalityIds() != null) {
			ad.setModalities(resolveCatalogs(request.getModalityIds(), CatalogType.MODALITY, "modalidades"));
		}

		// RF-38: datos fisicos por defecto del perfil copiados al crear el
		// anuncio o cuando se pide explicitamente "Actualizar desde mi perfil".
		boolean fresh = ad.getId() == null;
		boolean refresh = Boolean.TRUE.equals(request.getRefreshFromProfile());
		if (request.getHairColor() != null) {
			ad.setHairColor(blankToNull(request.getHairColor()));
		} else if (fresh || refresh) {
			ad.setHairColor(profile.getHairColor());
		}
		if (request.getHeightCm() != null) {
			ad.setHeightCm(request.getHeightCm());
		} else if (fresh || refresh) {
			ad.setHeightCm(profile.getHeightCm());
		}
		if (request.getWeightKg() != null) {
			ad.setWeightKg(request.getWeightKg());
		} else if (fresh || refresh) {
			ad.setWeightKg(profile.getWeightKg());
		}
		if (request.getOrientation() != null) {
			ad.setOrientation(request.getOrientation());
		} else if (fresh || refresh) {
			ad.setOrientation(profile.getOrientation());
		}
		if (request.getBustCm() != null) {
			ad.setBustCm(request.getBustCm());
		} else if (fresh || refresh) {
			ad.setBustCm(profile.getBustCm());
		}
		if (request.getWaistCm() != null) {
			ad.setWaistCm(request.getWaistCm());
		} else if (fresh || refresh) {
			ad.setWaistCm(profile.getWaistCm());
		}
		if (request.getHipsCm() != null) {
			ad.setHipsCm(request.getHipsCm());
		} else if (fresh || refresh) {
			ad.setHipsCm(profile.getHipsCm());
		}
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private Set<Catalog> resolveCatalogs(Set<Long> ids, CatalogType expected, String label) {
		if (ids == null || ids.isEmpty()) {
			return new HashSet<>();
		}
		List<Catalog> found = catalogRepository.findAllById(ids);
		if (found.size() != ids.size()) {
			throw new BusinessRuleException("Catálogo inválido en " + label);
		}
		for (Catalog catalog : found) {
			if (catalog.getCatalogType() != expected) {
				throw new BusinessRuleException("Catálogo inválido en " + label);
			}
		}
		return new HashSet<>(found);
	}

	private void ensureDraftLimit(Long accountId) {
		long drafts = adRepository.countByProfile_Account_IdAccountAndStatus(accountId, AdStatus.DRAFT);
		if (drafts >= maxDraftsPerAccount) {
			throw new BusinessRuleException("Máximo " + maxDraftsPerAccount + " borradores por cuenta");
		}
	}

	private String validateTitle(String title) {
		String value = title == null ? "" : title.trim();
		if (value.isBlank()) {
			throw new BusinessRuleException("El título del anuncio es obligatorio");
		}
		if (value.length() > 70) {
			throw new BusinessRuleException("El título no puede superar 70 caracteres");
		}
		return value;
	}

	private String truncateTitle(String value) {
		String title = value == null ? "Anuncio" : value.trim();
		return title.length() > 70 ? title.substring(0, 70).trim() : title;
	}

	private String uniqueSlug(String title, Long excludeId) {
		String base = Slugs.slugify(title);
		if (base.isBlank()) {
			base = "anuncio";
		}
		if (base.length() > 140) {
			base = base.substring(0, 140);
		}
		String candidate = base;
		int suffix = 2;
		while (excludeId == null ? adRepository.existsBySlug(candidate)
				: adRepository.existsBySlugAndIdNot(candidate, excludeId)) {
			candidate = base + "-" + suffix++;
		}
		return candidate;
	}

	private AdResponseDto toDto(Ad ad) {
		AdCompleteness.Result completeness = AdCompleteness.evaluate(ad);
		return AdResponseDto.builder()
				.id(ad.getId())
				.profileId(ad.getProfile() == null ? null : ad.getProfile().getId())
				.title(ad.getTitle())
				.slug(ad.getSlug())
				.status(ad.getStatus().name())
				.city(ad.getCity())
				.zoneSlug(ad.getZoneSlug())
				.summary(ad.getSummary())
				.description(ad.getDescription())
				.priceFrom(ad.getPriceFrom())
				.currency(ad.getCurrency())
				.availableAllDay(ad.isAvailableAllDay())
				.scheduleFrom(ad.getScheduleFrom())
				.scheduleTo(ad.getScheduleTo())
				.coverPhotoId(ad.getCoverPhoto() == null ? null : ad.getCoverPhoto().getId())
				.coverUrl(ad.getCoverPhoto() == null ? null : ad.getCoverPhoto().getUrl())
				.publishedAt(ad.getPublishedAt())
				.featuredUntil(ad.getFeaturedUntil())
				.availableNowUntil(ad.getAvailableNowUntil())
				.moderationReason(ad.getModerationReason())
				.createdAt(ad.getCreatedAt())
				.updatedAt(ad.getUpdatedAt())
				.photoIds(ad.getPhotos().stream().map(photo -> photo.getPhoto().getId()).toList())
				.serviceIds(ad.getServices().stream().map(Catalog::getId).collect(Collectors.toSet()))
				.modalityIds(ad.getModalities().stream().map(Catalog::getId).collect(Collectors.toSet()))
				.hairColor(ad.getHairColor())
				.heightCm(ad.getHeightCm())
				.weightKg(ad.getWeightKg())
				.orientation(ad.getOrientation())
				.bustCm(ad.getBustCm())
				.waistCm(ad.getWaistCm())
				.hipsCm(ad.getHipsCm())
				.completion(completeness.percent())
				.completionSteps(completeness.steps().stream()
						.map(step -> AdCompletionStepDto.builder().code(step.code()).done(step.done()).build())
						.toList())
				.build();
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + email));
	}

	private Profile findOwnedProfile(User user, Long profileId) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado: " + profileId));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Perfil no encontrado: " + profileId);
		}
		return profile;
	}

	private record OwnedAd(Ad ad, Profile profile) {
	}

	private OwnedAd findOwnedAd(User user, Long adId) {
		Ad ad = adRepository.findById(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		Long profileId = ad.getProfile() == null ? null : ad.getProfile().getId();
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado"));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Anuncio no encontrado: " + adId);
		}
		return new OwnedAd(ad, profile);
	}
}
