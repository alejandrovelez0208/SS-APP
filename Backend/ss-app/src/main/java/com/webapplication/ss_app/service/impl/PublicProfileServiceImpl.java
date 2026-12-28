package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.response.AvailableNowDto;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.ZoneDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

/**
 * Compatibilidad de los endpoints publicos legados /api/public/profiles*.
 * Toda la fuente de verdad publica vive en {@link PublicAdService} / tabla ad.
 */
@Service
@RequiredArgsConstructor
public class PublicProfileServiceImpl implements PublicProfileService {

	private final PublicAdService publicAdService;

	private final AdRepository adRepository;

	private final ProfileRepository profileRepository;

	private final UserRepository userRepository;

	private final ZoneRepository zoneRepository;

	private final SiteConfigService siteConfigService;

	@Value("${app.available-now.ttl-minutes:120}")
	private long availableNowTtlMinutes;

	@Override
	@Transactional(readOnly = true)
	public PublicProfilePageDto search(String search, String city, String zone, Gender gender, Long serviceId,
			Long modalityId, boolean availableNow, int page, int size) {
		return publicAdService.search(search, city, zone, gender, serviceId, modalityId, availableNow, page, size);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getById(Long id) {
		return publicAdService.getCanonicalByProfileId(id);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getBySlug(String slug) {
		return publicAdService.getBySlug(slug);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getPreview(String email, Long id) {
		List<Ad> ads = adRepository.findByProfile_IdOrderByUpdatedAtDesc(id);
		Ad ad = ads.stream().filter(item -> item.getStatus() == AdStatus.ACTIVE).findFirst()
				.orElse(ads.isEmpty() ? null : ads.get(0));
		if (ad == null) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}
		return publicAdService.getPreview(email, ad.getId());
	}

	@Override
	@Transactional(readOnly = true)
	public List<ZoneDto> getActiveZones() {
		int indexThreshold = siteConfigService.intValue("catalog_index_threshold", 5);
		return zoneRepository.findByActiveTrueOrderByNameAsc().stream()
				.map(zone -> {
					long profileCount = adRepository.countPublicByZoneSlug(zone.getSlug(), AdStatus.ACTIVE,
							AccountStatus.ACTIVE);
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
							.indexable(profileCount >= indexThreshold)
							.build();
				})
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<PublicSitemapEntryDto> getSitemapEntries() {
		return publicAdService.getSitemapEntries();
	}

	@Override
	@Transactional
	public AvailableNowDto setAvailableNow(String email, Long profileId, boolean active) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}
		Instant until = active ? Instant.now().plus(availableNowTtlMinutes, ChronoUnit.MINUTES) : null;
		List<Ad> ads = adRepository.findByProfile_IdOrderByUpdatedAtDesc(profileId);
		for (Ad ad : ads) {
			ad.setAvailableNowUntil(until);
		}
		if (!ads.isEmpty()) {
			adRepository.saveAll(ads);
		}
		return AvailableNowDto.builder().availableNow(active).availableNowUntil(until).build();
	}

	@Override
	@Transactional
	public String recordContact(Long id, String ip, String userAgent, String channel) {
		Ad ad = findActiveAd(id);
		return publicAdService.recordContact(ad.getId(), ip, userAgent, channel);
	}

	@Override
	@Transactional
	public String recordContact(Long id, String ip, String userAgent, String channel, String viewerEmail) {
		Ad ad = findActiveAd(id);
		return publicAdService.recordContact(ad.getId(), ip, userAgent, channel, viewerEmail);
	}

	@Override
	@Transactional
	public void recordView(Long id, String ip, String userAgent) {
		Ad ad = findActiveAd(id);
		publicAdService.recordView(ad.getId(), ip, userAgent);
	}

	@Override
	@Transactional
	public void recordView(Long id, String ip, String userAgent, String viewerEmail) {
		Ad ad = findActiveAd(id);
		publicAdService.recordView(ad.getId(), ip, userAgent, viewerEmail);
	}

	private Ad findActiveAd(Long profileId) {
		return adRepository.findFirstByProfile_IdAndStatus(profileId, AdStatus.ACTIVE)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));
	}
}
