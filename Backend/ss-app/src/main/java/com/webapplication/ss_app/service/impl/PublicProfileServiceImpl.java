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
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePhotoDto;
import com.webapplication.ss_app.dtos.response.PublicProfileSummaryDto;
import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.ZoneDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileContactEvent;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.Zone;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.exception.TooManyAttemptsException;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVideoRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublicProfileServiceImpl implements PublicProfileService {

	private static final String VIEW = "VIEW";

	private static final String CONTACT_CLICK = "CONTACT_CLICK";

	private final ProfileRepository profileRepository;

	private final ZoneRepository zoneRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final AdSlugHistoryRepository adSlugHistoryRepository;

	private final UserRepository userRepository;

	private final ProfileReportRepository profileReportRepository;

	private final ProfileVideoRepository profileVideoRepository;

	@Value("${app.contact.ip-salt:change-me}")
	private String ipSalt;

	@Value("${app.contact.rate-limit-per-hour:30}")
	private long contactRateLimit;

	@Value("${app.contact.view-limit-per-hour:120}")
	private long viewRateLimit;

	@Value("${app.available-now.ttl-minutes:120}")
	private long availableNowTtlMinutes;

	@Value("${app.brand.name:SweetScort}")
	private String brandName;

	@Value("${app.contact.whatsapp-message-template:Hola, vi tu perfil en {brand}, ¿estás disponible?}")
	private String whatsappMessageTemplate;

	@Override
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

		Page<Long> idsPage = profileRepository.findPublicProfileIds(ProfileStatus.ACTIVE,
				AccountStatus.ACTIVE, searchPattern, cityFilter, zoneFilter, gender,
				serviceFilter, modalityFilter, Instant.now(), availableNow, PageRequest.of(safePage, safeSize));

		List<Long> ids = idsPage.getContent();
		List<PublicProfileSummaryDto> content = List.of();

		if (!ids.isEmpty()) {
			List<Profile> profiles = profileRepository.findByIdsWithAccountAndPhotos(ids);
			Map<Long, Profile> profilesById = profiles.stream()
					.collect(Collectors.toMap(Profile::getId, Function.identity(), (first, ignored) -> first));

			content = ids.stream()
					.map(profilesById::get)
					.filter(Objects::nonNull)
					.map(this::toSummary)
					.toList();
		}

		return new PublicProfilePageDto(content, idsPage.getTotalElements(), idsPage.getTotalPages(), safePage,
				safeSize);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getById(Long id) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		if (!isPublic(profile)) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}
		return toDetail(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getBySlug(String slug) {
		Profile profile = profileRepository.findByAdSlugWithDetails(slug)
				.or(() -> profileRepository.findByProfileSlugWithDetails(slug))
				.or(() -> adSlugHistoryRepository.findFirstByOldSlugOrderByCreatedAtDesc(slug)
						.flatMap(history -> profileRepository.findByIdWithAccountAndPhotos(history.getProfileId())))
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + slug));

		if (!isPublic(profile)) {
			throw new ResourceNotFoundException("Profile not found: " + slug);
		}
		return toDetail(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getPreview(String email, Long id) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));
		var user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}
		return toDetail(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ZoneDto> getActiveZones() {
		return zoneRepository.findByActiveTrueOrderByNameAsc().stream()
				.map(zone -> toZone(zone, profileRepository.countPublicByZoneSlug(
						zone.getSlug(), ProfileStatus.ACTIVE, AccountStatus.ACTIVE)))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<PublicSitemapEntryDto> getSitemapEntries() {
		return profileRepository
				.findPublicProfilesForSitemap(ProfileStatus.ACTIVE, AccountStatus.ACTIVE)
				.stream()
				.map(profile -> PublicSitemapEntryDto.builder()
						.id(profile.getId())
						.slug(canonicalSlug(profile))
						.zoneSlug(profile.getZoneSlug())
						.citySlug(profile.getZoneSlug() == null ? null : citySlugFor(profile.getZoneSlug()))
						.updatedAt(profile.getUpdatedAt())
						.build())
				.toList();
	}

	@Override
	@Transactional
	public com.webapplication.ss_app.dtos.response.AvailableNowDto setAvailableNow(String email, Long id,
			boolean active) {
		Profile profile = findPublicProfile(id);
		var user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}
		if (active) {
			profile.setAvailableNowUntil(Instant.now().plus(availableNowTtlMinutes, ChronoUnit.MINUTES));
		} else {
			profile.setAvailableNowUntil(null);
		}
		profileRepository.save(profile);
		return com.webapplication.ss_app.dtos.response.AvailableNowDto.builder()
				.availableNow(active)
				.availableNowUntil(profile.getAvailableNowUntil())
				.build();
	}

	@Override
	@Transactional
	public String recordContact(Long id, String ip, String userAgent, String channel) {
		Profile profile = findPublicProfile(id);
		String phone = digits(profile.getPhoneCountryCode()) + digits(profile.getPhoneNumber());
		if (phone.isBlank()) {
			throw new ResourceNotFoundException("Profile has no contact number");
		}

		registerEvent(id, CONTACT_CLICK, ip, userAgent, contactRateLimit);
		if (channel != null && "telegram".equalsIgnoreCase(channel.trim())) {
			return "https://t.me/+" + phone;
		}
		String message = whatsappMessageTemplate == null ? ""
				: whatsappMessageTemplate.replace("{brand}", brandName == null ? "" : brandName);
		String suffix = message.isBlank() ? ""
				: "?text=" + java.net.URLEncoder.encode(message, StandardCharsets.UTF_8);
		return "https://wa.me/" + phone + suffix;
	}

	@Override
	@Transactional
	public void recordView(Long id, String ip, String userAgent) {
		findPublicProfile(id);
		registerEvent(id, VIEW, ip, userAgent, viewRateLimit);
	}

	private void registerEvent(Long profileId, String type, String ip, String userAgent, long limit) {
		String ipHash = hash(ip);
		long recent = contactEventRepository.countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(profileId,
				type, ipHash, Instant.now().minus(1, ChronoUnit.HOURS));
		if (recent >= limit) {
			throw new TooManyAttemptsException("Too many requests. Try again later.");
		}

		ProfileContactEvent event = new ProfileContactEvent();
		event.setProfileId(profileId);
		event.setEventType(type);
		event.setIpHash(ipHash);
		event.setUserAgentHash(hash(userAgent));
		contactEventRepository.save(event);
	}

	private Profile findPublicProfile(Long id) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));
		if (!isPublic(profile)) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}
		return profile;
	}

	private PublicProfileDetailDto toDetail(Profile profile) {
		Long id = profile.getId();
		List<Catalog> services = profileRepository.findServicesByProfileId(id);
		List<Catalog> departures = profileRepository.findDeparturesByProfileId(id);
		List<Catalog> channels = profileRepository.findChannelsByProfileId(id);
		List<Catalog> modalities = profileRepository.findModalitiesByProfileId(id);

		return PublicProfileDetailDto.builder()
				.id(profile.getId())
				.profileName(publicTitle(profile))
				.adTitle(profile.getAdTitle())
				.slug(canonicalSlug(profile))
				.zoneSlug(profile.getZoneSlug())
				.verificationLevel(profile.getVerificationLevel().name())
				.photosVerified(profile.getPhotosVerifiedAt() != null)
				.ageVerifiedAt(profile.getAgeVerifiedAt())
				.identityVerifiedAt(profile.getIdentityVerifiedAt())
				.photosVerifiedAt(profile.getPhotosVerifiedAt())
				.headlineEn(profile.getHeadlineEn())
				.aboutShortEn(profile.getAboutShortEn())
				.cleanHistory(profileReportRepository.countByProfile_IdAndStatusAndCreatedAtAfter(id,
						com.webapplication.ss_app.dtos.enums.ReportStatus.REVIEWED,
						Instant.now().minus(365, ChronoUnit.DAYS)) == 0)
				.video(profileVideoRepository
						.findFirstByProfile_IdAndModerationStatusOrderByCreatedAtDesc(id, ModerationStatus.APPROVED)
						.map(video -> com.webapplication.ss_app.dtos.response.PublicVideoDto.builder()
								.id(video.getId())
								.url(video.getUrl())
								.durationSeconds(video.getDurationSeconds())
								.build())
						.orElse(null))
				.headline(profile.getHeadline())
				.aboutShort(profile.getAboutShort())
				.aboutLong(profile.getAboutLong())
				.age(profile.getAge())
				.city(profile.getCity())
				.country(profile.getCountry())
				.hairColor(profile.getHairColor())
				.heightCm(profile.getHeightCm())
				.weightKg(profile.getWeightKg())
				.orientation(profile.getOrientation())
				.phoneCountryCode(profile.getPhoneCountryCode())
				.phoneNumber(profile.getPhoneNumber())
				.website(profile.getWebsite())
				.basicRate(profile.getBasicRate())
				.currency(profile.getCurrency())
				.availableAllDay(profile.isAvailableAllDay())
				.availableNow(isAvailableNow(profile))
				.scheduleFrom(profile.getScheduleFrom())
				.scheduleTo(profile.getScheduleTo())
				.services(namesOf(services))
				.departures(namesOf(departures))
				.channels(namesOf(channels))
				.modalities(namesOf(modalities))
				.photos(visiblePhotos(profile).stream().map(this::toPhoto).toList())
				.build();
	}

	private PublicProfileSummaryDto toSummary(Profile profile) {
		List<ProfilePhoto> photos = visiblePhotos(profile);
		ProfilePhoto cover = photos.stream().filter(ProfilePhoto::isPrimaryPhoto).findFirst()
				.orElse(photos.isEmpty() ? null : photos.get(0));

		return PublicProfileSummaryDto.builder()
				.id(profile.getId())
				.profileName(publicTitle(profile))
				.adTitle(profile.getAdTitle())
				.slug(canonicalSlug(profile))
				.zoneSlug(profile.getZoneSlug())
				.verificationLevel(profile.getVerificationLevel().name())
				.headline(profile.getHeadline())
				.age(profile.getAge())
				.city(profile.getCity())
				.country(profile.getCountry())
				.coverUrl(cover == null ? null : cover.getUrl())
				.basicRate(profile.getBasicRate())
				.currency(profile.getCurrency())
				.verified(true)
				.availableNow(isAvailableNow(profile))
				.build();
	}

	private ZoneDto toZone(Zone zone, long profileCount) {
		return ZoneDto.builder()
				.id(zone.getId())
				.slug(zone.getSlug())
				.name(zone.getName())
				.city(zone.getCity())
				.citySlug(zone.getCitySlug())
				.seoTitle(zone.getSeoTitle())
				.seoDescription(zone.getSeoDescription())
				.introText(zone.getIntroText())
				.profileCount(profileCount)
				.build();
	}

	private PublicProfilePhotoDto toPhoto(ProfilePhoto photo) {
		return PublicProfilePhotoDto.builder()
				.id(photo.getId())
				.url(photo.getUrl())
				.cover(photo.isPrimaryPhoto())
				.sortOrder(photo.getSortOrder())
				.photosVerified(photo.isPhotosVerified())
				.build();
	}

	private List<String> namesOf(List<Catalog> catalogs) {
		return catalogs.stream().map(Catalog::getName).toList();
	}

	private List<ProfilePhoto> visiblePhotos(Profile profile) {
		if (profile.getPhotos() == null) {
			return List.of();
		}
		return profile.getPhotos().stream()
				.filter(photo -> photo.getModerationStatus() == ModerationStatus.APPROVED)
				.filter(photo -> photo.getVisibility() == PhotoVisibility.PUBLIC)
				.toList();
	}

	private boolean isAvailableNow(Profile profile) {
		return profile.getAvailableNowUntil() != null && profile.getAvailableNowUntil().isAfter(Instant.now());
	}

	private String publicTitle(Profile profile) {
		return profile.getAdTitle() != null && !profile.getAdTitle().isBlank()
				? profile.getAdTitle()
				: profile.getProfileName();
	}

	private String canonicalSlug(Profile profile) {
		return profile.getAdSlug() != null && !profile.getAdSlug().isBlank()
				? profile.getAdSlug()
				: profile.getProfileSlug();
	}

	private boolean isPublic(Profile profile) {
		Account account = profile.getAccount();
		return profile.getStatus() == ProfileStatus.ACTIVE
				&& profile.getAdStatus() == com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
				&& profile.getVerificationLevel() != null
				&& profile.getVerificationLevel().canPublish()
				&& account != null
				&& account.getStatus() == AccountStatus.ACTIVE
				&& account.getOwner() != null
				&& account.getOwner().isEnabled();
	}

	private String citySlugFor(String zoneSlug) {
		return zoneRepository.findBySlugAndActiveTrue(zoneSlug).map(Zone::getCitySlug).orElse(null);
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
