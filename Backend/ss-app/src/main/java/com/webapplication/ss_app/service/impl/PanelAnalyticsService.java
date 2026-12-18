package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.response.PanelAnalyticsOverviewDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PanelAnalyticsService {

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final AdRepository adRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final SiteConfigService siteConfigService;

	@Value("${app.analytics.period-days:30}")
	private long periodDays;

	@Value("${app.benchmark.min-profiles:3}")
	private int minComparableProfiles;

	@Transactional(readOnly = true)
	public PanelAnalyticsOverviewDto getOverview(String email, Long profileId) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}

		int effectivePeriodDays = siteConfigService.intValue("analytics_period_days", (int) periodDays);
		int effectiveMinProfiles = siteConfigService.intValue("benchmark_min_profiles", minComparableProfiles);
		Instant now = Instant.now();
		Instant since = now.minus(effectivePeriodDays, ChronoUnit.DAYS);
		Ad activeAd = adRepository.findByProfile_IdOrderByUpdatedAtDesc(profileId).stream()
				.filter(ad -> ad.getStatus() == AdStatus.ACTIVE)
				.findFirst().orElse(null);
		boolean visible = activeAd != null
				&& profile.getStatus() != ProfileStatus.INACTIVE
				&& profile.getVerificationLevel() != null
				&& profile.getVerificationLevel().canPublish();

		Integer position = null;
		long total = 0;
		Double benchmarkAverage = null;
		int benchmarkCount = 0;
		boolean benchmarkAvailable = false;
		String zoneSlug = activeAd == null ? null : activeAd.getZoneSlug();

		if (visible && zoneSlug != null && !zoneSlug.isBlank()) {
			List<Long> adIds = adRepository.findPublicAdIdsByZoneOrdered(zoneSlug, AdStatus.ACTIVE,
					AccountStatus.ACTIVE, now);
			total = adIds.size();
			int index = adIds.indexOf(activeAd.getId());
			if (index >= 0) {
				position = index + 1;
			}

			List<Long> comparableProfileIds = new ArrayList<>(adRepository
					.findPublicProfileIdsByZoneAndLevel(zoneSlug, profile.getVerificationLevel(), AdStatus.ACTIVE,
							AccountStatus.ACTIVE));
			comparableProfileIds.remove(profileId);
			if (comparableProfileIds.size() >= effectiveMinProfiles) {
				long totalClicks = contactEventRepository.countByProfileIdsAndEventTypeAndOccurredAtAfter(
						comparableProfileIds, "CONTACT_CLICK", since);
				benchmarkAverage = (double) totalClicks / comparableProfileIds.size();
				benchmarkCount = comparableProfileIds.size();
				benchmarkAvailable = true;
			}
		}

		return PanelAnalyticsOverviewDto.builder()
				.profileId(profileId)
				.zoneSlug(zoneSlug)
				.visible(visible)
				.zonePosition(position)
				.zoneTotal(total)
				.viewsLast30Days(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtAfter(profileId,
						"VIEW", since))
				.contactClicksLast30Days(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtAfter(
						profileId, "CONTACT_CLICK", since))
				.benchmarkAverageClicks(benchmarkAverage)
				.benchmarkProfileCount(benchmarkCount)
				.benchmarkAvailable(benchmarkAvailable)
				.periodDays(effectivePeriodDays)
				.build();
	}
}
