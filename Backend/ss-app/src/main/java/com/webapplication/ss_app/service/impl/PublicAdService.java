package com.webapplication.ss_app.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.dtos.enums.Role;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePhotoDto;
import com.webapplication.ss_app.dtos.response.PublicProfileShowcaseDto;
import com.webapplication.ss_app.dtos.response.PublicProfileSummaryDto;
import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.PublicVideoDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileContactEvent;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.exception.TooManyAttemptsException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfilePhotoRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVideoRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublicAdService {

	private static final String VIEW = "VIEW";
	private static final String CONTACT_CLICK = "CONTACT_CLICK";
	private static final String GALLERY_OPEN = "GALLERY_OPEN";
	private static final String DEFAULT_INTERNAL_USER_AGENTS = "Googlebot,Bingbot,DuckDuckBot,YandexBot,AhrefsBot,"
			+ "SemrushBot,MJ12bot,PetalBot,UptimeRobot,Pingdom,StatusCake,Better Uptime,Better Stack,Uptime Kuma,"
			+ "curl,wget,PostmanRuntime,python-requests,k6,JMeter,HeadlessChrome,Playwright";

	private final AdRepository adRepository;
	private final AdSlugHistoryRepository adSlugHistoryRepository;
	private final ProfileRepository profileRepository;
	private final UserRepository userRepository;
	private final ProfileContactEventRepository contactEventRepository;
	private final ProfileReportRepository profileReportRepository;
	private final ProfileVideoRepository profileVideoRepository;
	private final ProfilePhotoRepository profilePhotoRepository;

	private final SiteConfigService siteConfigService;

	@Value("${app.contact.ip-salt:change-me}")
	private String ipSalt;
	@Value("${app.contact.rate-limit-per-hour:30}")
	private long contactRateLimit;
	@Value("${app.contact.view-limit-per-hour:120}")
	private long viewRateLimit;
	@Value("${app.brand.name:}")
	private String brandName;
	@Value("${app.contact.whatsapp-message-template:}")
	private String whatsappMessageTemplate;

	@Value("${app.ads.new-days:7}")
	private long newAdDays;

	@Transactional(readOnly = true)
	public PublicProfilePageDto search(String search, String city, String zone, Gender gender, Long serviceId,
			Long modalityId, boolean availableNow, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 24);
		String searchPattern = "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";
		String cityFilter = city == null ? "" : city.trim();
		String zoneFilter = zone == null ? "" : zone.trim();
		Long serviceFilter = serviceId == null ? -1L : serviceId;
		Long modalityFilter = modalityId == null ? -1L : modalityId;
		Instant now = Instant.now();
		Page<Long> idsPage = adRepository.findPublicAdIds(AdStatus.ACTIVE, AccountStatus.ACTIVE, searchPattern,
				cityFilter, zoneFilter, gender, serviceFilter, modalityFilter, availableNow, now,
				PageRequest.of(safePage, safeSize));
		List<Long> ids = idsPage.getContent();
		List<PublicProfileSummaryDto> content = List.of();
		if (!ids.isEmpty()) {
			List<Ad> ads = adRepository.findByIdsWithProfile(ids);
			Map<Long, Ad> adsById = ads.stream()
					.collect(Collectors.toMap(Ad::getId, Function.identity(), (a, b) -> a));
			long effectiveNewAdDays = effectiveNewAdDays();
			content = ids.stream().map(adsById::get).filter(Objects::nonNull).filter(this::isPublic)
					.map(ad -> toSummary(ad, effectiveNewAdDays)).toList();
		}
		return new PublicProfilePageDto(content, idsPage.getTotalElements(), idsPage.getTotalPages(), safePage,
				safeSize);
	}

	@Transactional(readOnly = true)
	public PublicProfileDetailDto getById(Long adId) {
		Ad ad = findPublicAd(adId);
		return toDetail(ad);
	}

	@Transactional(readOnly = true)
	public PublicProfileDetailDto getBySlug(String slug) {
		Ad ad = adRepository.findBySlugWithDetails(slug)
				.or(() -> adSlugHistoryRepository.findFirstByOldSlugOrderByCreatedAtDesc(slug)
						.flatMap(history -> adRepository.findByIdWithDetails(history.getAdId())))
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + slug));
		if (!isPublic(ad)) {
			throw new ResourceNotFoundException("Anuncio no encontrado: " + slug);
		}
		return toDetail(ad);
	}

	@Transactional(readOnly = true)
	public PublicProfileDetailDto getCanonicalByProfileId(Long profileId) {
		Ad ad = adRepository.findFirstByProfile_IdAndStatus(profileId, AdStatus.ACTIVE)
				.flatMap(found -> adRepository.findByIdWithDetails(found.getId()))
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado"));
		if (!isPublic(ad)) {
			throw new ResourceNotFoundException("Anuncio no encontrado");
		}
		return toDetail(ad);
	}

	@Transactional(readOnly = true)
	public PublicProfileDetailDto getPreview(String email, Long adId) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		Ad ad = adRepository.findByIdWithDetails(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		Profile profile = ad.getProfile();
		if (profile == null || profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Anuncio no encontrado: " + adId);
		}
		return toDetail(ad);
	}

	@Transactional
	public void recordView(Long adId, String ip, String userAgent) {
		recordView(adId, ip, userAgent, null);
	}

	@Transactional
	public void recordView(Long adId, String ip, String userAgent, String viewerEmail) {
		Ad ad = findPublicAd(adId);
		if (isInternalTraffic(ad.getProfile(), userAgent, viewerEmail)) {
			log.info("Excluded {} event for ad {} (internal traffic)", VIEW, ad.getId());
			return;
		}
		registerEvent(ad, VIEW, ip, userAgent, viewRateLimit);
	}

	@Transactional
	public void recordGalleryOpen(Long adId, String ip, String userAgent) {
		recordGalleryOpen(adId, ip, userAgent, null);
	}

	@Transactional
	public void recordGalleryOpen(Long adId, String ip, String userAgent, String viewerEmail) {
		Ad ad = findPublicAd(adId);
		if (isInternalTraffic(ad.getProfile(), userAgent, viewerEmail)) {
			log.info("Excluded {} event for ad {} (internal traffic)", GALLERY_OPEN, ad.getId());
			return;
		}
		registerEvent(ad, GALLERY_OPEN, ip, userAgent, viewRateLimit);
	}

	@Transactional(readOnly = true)
	public PublicProfileShowcaseDto getProfileShowcase(Long profileId) {
		Profile profile = findPublicProfileForShowcase(profileId);
		List<ProfilePhoto> galleryPhotos = profilePhotoRepository
				.findByProfile_IdAndModerationStatusAndVisibilityOrderByPrimaryPhotoDescSortOrderAscIdAsc(
						profileId, ModerationStatus.APPROVED, PhotoVisibility.PUBLIC);
		return PublicProfileShowcaseDto.builder()
				.id(profile.getId())
				.profileAlias(profile.getProfileName())
				.age(com.webapplication.ss_app.util.AgeCalculator.age(profile.getBirthDate()))
				.gender(profile.getGender() == null ? null : profile.getGender().name())
				.hairColor(profile.getHairColor())
				.heightCm(profile.getHeightCm())
				.weightKg(profile.getWeightKg())
				.orientation(profile.getOrientation() == null ? null : profile.getOrientation().name())
				.bustCm(profile.getBustCm())
				.waistCm(profile.getWaistCm())
				.hipsCm(profile.getHipsCm())
				.country(profile.getCountry())
				.nationality(profile.getNationality())
				.website(profile.getWebsite())
				.contactInstructions(profile.getContactInstructions())
				.channels(profileRepository.findChannelsByProfileId(profileId).stream().map(Catalog::getName)
						.toList())
				.verificationLevel(profile.getVerificationLevel() == null ? null
						: profile.getVerificationLevel().name())
				.photosVerified(profile.getPhotosVerifiedAt() != null)
				.ageVerifiedAt(profile.getAgeVerifiedAt())
				.identityVerifiedAt(profile.getIdentityVerifiedAt())
				.photosVerifiedAt(profile.getPhotosVerifiedAt())
				.cleanHistory(hasCleanHistory(profileId))
				.video(findApprovedVideo(profileId))
				.photos(galleryPhotos.stream()
						.map(photo -> toProfilePhoto(photo, photo.isPrimaryPhoto()))
						.toList())
				.build();
	}

	@Transactional
	public void recordProfileGalleryOpen(Long profileId, String ip, String userAgent) {
		recordProfileGalleryOpen(profileId, ip, userAgent, null);
	}

	@Transactional
	public void recordProfileGalleryOpen(Long profileId, String ip, String userAgent, String viewerEmail) {
		findPublicProfileForShowcase(profileId);
		Ad publicAd = firstPublicActiveAd(profileId);
		if (isInternalTraffic(publicAd.getProfile(), userAgent, viewerEmail)) {
			log.info("Excluded {} event for profile {} (internal traffic)", GALLERY_OPEN, profileId);
			return;
		}
		registerEvent(publicAd, GALLERY_OPEN, ip, userAgent, viewRateLimit);
	}

	@Transactional
	public String recordProfileContact(Long profileId, String ip, String userAgent, String channel) {
		return recordProfileContact(profileId, ip, userAgent, channel, null);
	}

	@Transactional
	public String recordProfileContact(Long profileId, String ip, String userAgent, String channel,
			String viewerEmail) {
		findPublicProfileForShowcase(profileId);
		Ad publicAd = firstPublicActiveAd(profileId);
		return recordContact(publicAd.getId(), ip, userAgent, channel, viewerEmail);
	}

	private Ad firstPublicActiveAd(Long profileId) {
		return adRepository.findByProfile_IdAndStatus(profileId, AdStatus.ACTIVE).stream()
				.filter(this::isPublic)
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado: " + profileId));
	}

	@Transactional
	public String recordContact(Long adId, String ip, String userAgent, String channel) {
		return recordContact(adId, ip, userAgent, channel, null);
	}

	@Transactional
	public String recordContact(Long adId, String ip, String userAgent, String channel, String viewerEmail) {
		Ad ad = findPublicAd(adId);
		Profile profile = ad.getProfile();
		String phone = digits(profile.getPhoneCountryCode()) + digits(profile.getPhoneNumber());
		if (phone.isBlank()) {
			throw new ResourceNotFoundException("Profile has no contact number");
		}
		if (isInternalTraffic(profile, userAgent, viewerEmail)) {
			log.info("Excluded {} event for ad {} (internal traffic)", CONTACT_CLICK, ad.getId());
		} else {
			registerEvent(ad, CONTACT_CLICK, ip, userAgent, contactRateLimit);
		}
		if (channel != null && "telegram".equalsIgnoreCase(channel.trim())) {
			return "https://t.me/+" + phone;
		}
		String template = siteConfigService.valueOr("whatsapp_message_template", whatsappMessageTemplate);
		String brand = siteConfigService.valueOr("brand_name", brandName == null ? "" : brandName);
		String message = template == null ? "" : template.replace("{brand}", brand == null ? "" : brand);
		String suffix = message.isBlank() ? ""
				: "?text=" + java.net.URLEncoder.encode(message, StandardCharsets.UTF_8);
		return "https://wa.me/" + phone + suffix;
	}

	@Transactional(readOnly = true)
	public List<PublicSitemapEntryDto> getSitemapEntries() {
		return adRepository.findByStatusWithProfile(AdStatus.ACTIVE).stream()
				.filter(this::isPublic)
				.map(ad -> PublicSitemapEntryDto.builder()
						.id(ad.getProfile().getId())
						.slug(ad.getSlug())
						.zoneSlug(ad.getZoneSlug())
						.citySlug(ad.getCity() == null ? null : com.webapplication.ss_app.util.Slugs.slugify(ad.getCity()))
						.updatedAt(ad.getUpdatedAt())
						.build())
				.filter(entry -> entry.getZoneSlug() != null)
				.toList();
	}

	private Ad findPublicAd(Long adId) {
		Ad ad = adRepository.findByIdWithDetails(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		if (!isPublic(ad)) {
			throw new ResourceNotFoundException("Anuncio no encontrado: " + adId);
		}
		return ad;
	}

	private boolean isPublic(Ad ad) {
		if (ad.getStatus() != AdStatus.ACTIVE || ad.getProfile() == null) {
			return false;
		}
		if (ad.getCity() == null || ad.getCity().isBlank()
				|| ad.getZoneSlug() == null || ad.getZoneSlug().isBlank()) {
			return false;
		}
		ProfilePhoto cover = ad.getCoverPhoto();
		if (cover == null || cover.getModerationStatus() != ModerationStatus.APPROVED) {
			return false;
		}
		Profile profile = ad.getProfile();
		Account account = profile.getAccount();
		return profile.getVerificationLevel() != null && profile.getVerificationLevel().canPublish()
				&& profile.getStatus() != com.webapplication.ss_app.dtos.enums.ProfileStatus.INACTIVE
				&& account != null && account.getStatus() == AccountStatus.ACTIVE
				&& account.getOwner() != null && account.getOwner().isEnabled();
	}

	private boolean isInternalTraffic(Profile profile, String userAgent, String viewerEmail) {
		if (userAgent != null && !userAgent.isBlank()) {
			String normalizedUa = userAgent.toLowerCase(java.util.Locale.ROOT);
			String configured = siteConfigService.valueOr("internal_traffic_user_agents",
					DEFAULT_INTERNAL_USER_AGENTS);
			String list = configured == null || configured.isBlank() ? DEFAULT_INTERNAL_USER_AGENTS : configured;
			for (String item : list.split(",")) {
				String token = item.trim().toLowerCase(java.util.Locale.ROOT);
				if (!token.isEmpty() && normalizedUa.contains(token)) {
					return true;
				}
			}
		}
		if (viewerEmail != null && !viewerEmail.isBlank()) {
			User user = userRepository.findByEmail(viewerEmail).orElse(null);
			if (user != null) {
				if (user.getRole() == Role.ADMIN || user.getRole() == Role.MODERATOR) {
					return true;
				}
				if (profile != null && profile.getAccount() != null && user.getAccount() != null
						&& profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
					return true;
				}
			}
		}
		return false;
	}

	private void registerEvent(Ad ad, String type, String ip, String userAgent, long limit) {
		String ipHash = hash(ip);
		long recent = contactEventRepository.countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(
				ad.getProfile().getId(), type, ipHash, Instant.now().minus(1, ChronoUnit.HOURS));
		if (recent >= limit) {
			throw new TooManyAttemptsException("Demasiadas solicitudes. Intenta de nuevo más tarde.");
		}
		ProfileContactEvent event = new ProfileContactEvent();
		event.setProfileId(ad.getProfile().getId());
		event.setAdId(ad.getId());
		event.setEventType(type);
		event.setIpHash(ipHash);
		event.setUserAgentHash(hash(userAgent));
		contactEventRepository.save(event);
	}

	private PublicProfileDetailDto toDetail(Ad ad) {
		Profile profile = ad.getProfile();
		ProfilePhoto cover = ad.getCoverPhoto();
		Long coverId = cover == null ? null : cover.getId();
		List<AdPhoto> adPhotos = ad.getPhotos() == null ? List.of() : ad.getPhotos();
		return PublicProfileDetailDto.builder()
				.id(profile.getId())
				.adId(ad.getId())
				.profileName(ad.getTitle())
				.profileAlias(profile.getProfileName())
				.adTitle(ad.getTitle())
				.coverUrl(cover == null ? null : cover.getUrl())
				.coverPhotoId(coverId)
				.slug(ad.getSlug())
				.zoneSlug(ad.getZoneSlug())
				.verificationLevel(profile.getVerificationLevel().name())
				.photosVerified(profile.getPhotosVerifiedAt() != null)
				.ageVerifiedAt(profile.getAgeVerifiedAt())
				.identityVerifiedAt(profile.getIdentityVerifiedAt())
				.photosVerifiedAt(profile.getPhotosVerifiedAt())
				.headlineEn(ad.getSummaryEn())
				.aboutShortEn(ad.getSummaryEn())
				.cleanHistory(hasCleanHistory(profile.getId()))
				.video(findApprovedVideo(profile.getId()))
				.headline(ad.getSummary())
				.aboutShort(ad.getSummary())
				.aboutLong(ad.getDescription())
				.age(com.webapplication.ss_app.util.AgeCalculator.age(profile.getBirthDate()))
				.city(ad.getCity())
				.country(profile.getCountry())
				.hairColor(ad.getHairColor())
				.heightCm(ad.getHeightCm())
				.weightKg(ad.getWeightKg())
				.orientation(ad.getOrientation())
				.phoneCountryCode(profile.getPhoneCountryCode())
				.phoneNumber(profile.getPhoneNumber())
				.website(profile.getWebsite())
				.contactInstructions(profile.getContactInstructions())
				.basicRate(ad.getPriceFrom())
				.currency(ad.getCurrency())
				.availableAllDay(ad.isAvailableAllDay())
				.availableNow(ad.getAvailableNowUntil() != null
						&& ad.getAvailableNowUntil().isAfter(Instant.now()))
				.scheduleFrom(ad.getScheduleFrom())
				.scheduleTo(ad.getScheduleTo())
				.services(ad.getServices().stream().map(Catalog::getName).sorted().toList())
				.departures(List.of())
				.channels(profileRepository.findChannelsByProfileId(profile.getId()).stream().map(Catalog::getName)
						.toList())
				.modalities(ad.getModalities().stream().map(Catalog::getName).sorted().toList())
				.photos(adPhotos.stream().map(this::toAdPhoto).toList())
				.build();
	}

	private boolean hasCleanHistory(Long profileId) {
		return profileReportRepository.countByProfile_IdAndStatusAndCreatedAtAfter(profileId, ReportStatus.REVIEWED,
				Instant.now().minus(siteConfigService.longValue("clean_history_months", 12) * 30L,
						ChronoUnit.DAYS)) == 0;
	}

	private PublicVideoDto findApprovedVideo(Long profileId) {
		return profileVideoRepository
				.findFirstByProfile_IdAndModerationStatusOrderByCreatedAtDesc(profileId, ModerationStatus.APPROVED)
				.map(video -> PublicVideoDto.builder().id(video.getId()).url(video.getUrl())
						.durationSeconds(video.getDurationSeconds()).build())
				.orElse(null);
	}

	private Profile findPublicProfileForShowcase(Long profileId) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado: " + profileId));
		boolean hasPublicAd = adRepository.findByProfile_IdAndStatus(profileId, AdStatus.ACTIVE).stream()
				.anyMatch(this::isPublic);
		if (!hasPublicAd) {
			throw new ResourceNotFoundException("Perfil no encontrado: " + profileId);
		}
		return profile;
	}

	private long effectiveNewAdDays() {
		long configured = siteConfigService.longValue("ads_new_days", newAdDays);
		if (configured < 1) {
			return newAdDays;
		}
		return Math.min(configured, 365);
	}

	private PublicProfileSummaryDto toSummary(Ad ad, long effectiveNewAdDays) {
		Profile profile = ad.getProfile();
		AdPhoto cover = ad.getPhotos() == null ? null : ad.getPhotos().stream().findFirst().orElse(null);
		Instant now = Instant.now();
		boolean newAd = ad.getPublishedAt() != null
				&& ad.getPublishedAt().isAfter(now.minus(effectiveNewAdDays, ChronoUnit.DAYS));
		com.webapplication.ss_app.entity.ProfilePhoto coverPhoto = ad.getCoverPhoto() != null
				? ad.getCoverPhoto()
				: (cover == null ? null : cover.getPhoto());
		return PublicProfileSummaryDto.builder()
				.id(profile.getId())
				.adId(ad.getId())
				.profileName(ad.getTitle())
				.adTitle(ad.getTitle())
				.slug(ad.getSlug())
				.zoneSlug(ad.getZoneSlug())
				.verificationLevel(profile.getVerificationLevel().name())
				.headline(ad.getSummary())
				.age(com.webapplication.ss_app.util.AgeCalculator.age(profile.getBirthDate()))
				.city(ad.getCity())
				.country(profile.getCountry())
				.coverUrl(ad.getCoverPhoto() != null ? ad.getCoverPhoto().getUrl()
						: (cover != null ? cover.getPhoto().getUrl() : null))
				.basicRate(ad.getPriceFrom())
				.currency(ad.getCurrency())
				.verified(true)
				.availableNow(ad.getAvailableNowUntil() != null
						&& ad.getAvailableNowUntil().isAfter(Instant.now()))
				.featured(ad.getFeaturedUntil() != null && ad.getFeaturedUntil().isAfter(now))
				.newAd(newAd)
				.coverPhotosVerified(coverPhoto != null && coverPhoto.isPhotosVerified())
				.services(ad.getServices().stream().map(Catalog::getName).sorted().limit(3).toList())
				.build();
	}

	private PublicProfilePhotoDto toProfilePhoto(ProfilePhoto photo, boolean cover) {
		return PublicProfilePhotoDto.builder()
				.id(photo.getId())
				.url(photo.getUrl())
				.cover(cover)
				.sortOrder(photo.getSortOrder())
				.photosVerified(photo.isPhotosVerified())
				.build();
	}

	private PublicProfilePhotoDto toAdPhoto(AdPhoto adPhoto) {
		return PublicProfilePhotoDto.builder()
				.id(adPhoto.getPhoto().getId())
				.url(adPhoto.getPhoto().getUrl())
				.cover(adPhoto.getPhoto().getId().equals(adPhoto.getAd().getCoverPhoto() == null ? null
						: adPhoto.getAd().getCoverPhoto().getId()))
				.sortOrder(adPhoto.getSortOrder())
				.photosVerified(adPhoto.getPhoto().isPhotosVerified())
				.build();
	}

	private String digits(String value) {
		return value == null ? "" : value.replaceAll("[^0-9]", "");
	}

	private String hash(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest((ipSalt + value).getBytes(StandardCharsets.UTF_8)));
		} catch (Exception exception) {
			return null;
		}
	}
}
