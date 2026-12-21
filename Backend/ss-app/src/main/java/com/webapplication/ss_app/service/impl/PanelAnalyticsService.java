package com.webapplication.ss_app.service.impl;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.response.PanelAnalyticsAccountDto;
import com.webapplication.ss_app.dtos.response.PanelAnalyticsOverviewDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileBoost;
import com.webapplication.ss_app.entity.ProfileContactEvent;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileBoostRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PanelAnalyticsService {

	private static final String VIEW = "VIEW";
	private static final String CONTACT_CLICK = "CONTACT_CLICK";
	private static final double MILLIS_PER_DAY = 86_400_000.0;

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final AdRepository adRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final ProfileBoostRepository profileBoostRepository;

	private final SubscriptionService subscriptionService;

	private final SiteConfigService siteConfigService;

	@Value("${app.analytics.period-days:30}")
	private long periodDays;

	@Value("${app.benchmark.min-profiles:3}")
	private int minComparableProfiles;

	@Transactional(readOnly = true)
	public PanelAnalyticsOverviewDto getOverview(String email, Long profileId) {
		User user = findUser(email);
		requireAnalytics(user);
		Profile profile = findOwnedProfile(user, profileId);

		int effectivePeriodDays = periodDays();
		int effectiveMinProfiles = minProfiles();
		Instant now = Instant.now();
		Instant since = now.minus(effectivePeriodDays, ChronoUnit.DAYS);
		Instant previousSince = since.minus(effectivePeriodDays, ChronoUnit.DAYS);

		List<ProfileContactEvent> events = contactEventRepository
				.findByProfileIdAndOccurredAtAfter(profileId, previousSince);
		List<ProfileContactEvent> currentEvents = events.stream()
				.filter(event -> !event.getOccurredAt().isBefore(since))
				.toList();
		List<ProfileContactEvent> previousEvents = events.stream()
				.filter(event -> event.getOccurredAt().isBefore(since))
				.toList();

		Counts current = counts(currentEvents);
		Counts previous = counts(previousEvents);
		VisibilityInfo visibility = visibility(profile, effectiveMinProfiles, since, now);
		List<ProfileBoost> boosts = profileBoostRepository
				.findByProfileIdAndEndsAtAfter(profileId, previousSince);

		return PanelAnalyticsOverviewDto.builder()
				.profileId(profileId)
				.zoneSlug(visibility.zoneSlug())
				.visible(visibility.visible())
				.zonePosition(visibility.zonePosition())
				.zoneTotal(visibility.zoneTotal())
				.viewsLast30Days(current.views())
				.uniqueViewsLast30Days(current.uniqueViews())
				.contactClicksLast30Days(current.contactClicks())
				.contactRate(current.contactRate())
				.previousViews(previous.views())
				.previousContactClicks(previous.contactClicks())
				.viewsChangePercent(changePercent(previous.views(), current.views()))
				.contactClicksChangePercent(changePercent(previous.contactClicks(), current.contactClicks()))
				.benchmarkAverageClicks(visibility.benchmarkAverageClicks())
				.benchmarkProfileCount(visibility.benchmarkProfileCount())
				.benchmarkAvailable(visibility.benchmarkAvailable())
				.periodDays(effectivePeriodDays)
				.dailySeries(dailySeries(currentEvents, since, now))
				.weekdayDemand(weekdayDemand(currentEvents))
				.hourDemand(hourDemand(currentEvents))
				.ads(adMetrics(visibility.ads(), currentEvents))
				.boostImpact(boostImpact(boosts, currentEvents, since, now, effectivePeriodDays))
				.build();
	}

	@Transactional(readOnly = true)
	public PanelAnalyticsAccountDto getAccountOverview(String email) {
		User user = findUser(email);
		requireAnalytics(user);
		Account account = user.getAccount();
		int effectivePeriodDays = periodDays();
		int effectiveMinProfiles = minProfiles();
		Instant now = Instant.now();
		Instant since = now.minus(effectivePeriodDays, ChronoUnit.DAYS);
		Instant previousSince = since.minus(effectivePeriodDays, ChronoUnit.DAYS);

		List<Profile> profiles = profileRepository.findByAccountIdWithPhotos(account.getIdAccount());
		List<Long> profileIds = profiles.stream().map(Profile::getId).toList();
		List<ProfileContactEvent> events = profileIds.isEmpty()
				? List.of()
				: contactEventRepository.findByProfileIdInAndOccurredAtAfter(profileIds, previousSince);
		List<ProfileContactEvent> currentEvents = events.stream()
				.filter(event -> !event.getOccurredAt().isBefore(since))
				.toList();
		List<ProfileContactEvent> previousEvents = events.stream()
				.filter(event -> event.getOccurredAt().isBefore(since))
				.toList();
		Counts current = counts(currentEvents);
		Counts previous = counts(previousEvents);

		List<PanelAnalyticsAccountDto.ProfileSummary> summaries = new ArrayList<>();
		for (Profile profile : profiles) {
			List<ProfileContactEvent> profileCurrent = currentEvents.stream()
					.filter(event -> profile.getId().equals(event.getProfileId()))
					.toList();
			Counts profileCounts = counts(profileCurrent);
			VisibilityInfo visibility = visibility(profile, effectiveMinProfiles, since, now);
			boolean boostActive = profileBoostRepository.findByProfileIdAndEndsAtAfter(profile.getId(), now)
					.stream().anyMatch(boost -> !boost.getStartsAt().isAfter(now)
							&& boost.getEndsAt().isAfter(now));
			summaries.add(PanelAnalyticsAccountDto.ProfileSummary.builder()
					.profileId(profile.getId())
					.profileName(profile.getProfileName())
					.visible(visibility.visible())
					.zoneSlug(visibility.zoneSlug())
					.zonePosition(visibility.zonePosition())
					.zoneTotal(visibility.zoneTotal())
					.views(profileCounts.views())
					.uniqueViews(profileCounts.uniqueViews())
					.contactClicks(profileCounts.contactClicks())
					.contactRate(profileCounts.contactRate())
					.benchmarkAvailable(visibility.benchmarkAvailable())
					.benchmarkAverageClicks(visibility.benchmarkAverageClicks())
					.boostActive(boostActive)
					.build());
		}
		summaries.sort(Comparator
				.comparingLong(PanelAnalyticsAccountDto.ProfileSummary::getContactClicks)
				.reversed()
				.thenComparing(Comparator.comparingLong(PanelAnalyticsAccountDto.ProfileSummary::getViews).reversed())
				.thenComparing(PanelAnalyticsAccountDto.ProfileSummary::getProfileName,
						Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
		for (int index = 0; index < summaries.size(); index += 1) {
			summaries.get(index).setRank(index + 1);
		}

		return PanelAnalyticsAccountDto.builder()
				.analyticsEnabled(true)
				.periodDays(effectivePeriodDays)
				.views(current.views())
				.uniqueViews(current.uniqueViews())
				.contactClicks(current.contactClicks())
				.contactRate(current.contactRate())
				.previousViews(previous.views())
				.previousContactClicks(previous.contactClicks())
				.viewsChangePercent(changePercent(previous.views(), current.views()))
				.contactClicksChangePercent(changePercent(previous.contactClicks(), current.contactClicks()))
				.profiles(summaries)
				.build();
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}

	private void requireAnalytics(User user) {
		SubscriptionDto subscription = subscriptionService.getForAccount(user.getAccount());
		if (!subscription.isAnalytics()) {
			throw new BusinessRuleException("La analítica está disponible en los planes Pro y Agency");
		}
	}

	private Profile findOwnedProfile(User user, Long profileId) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}
		return profile;
	}

	private int periodDays() {
		int configured = siteConfigService.intValue("analytics_period_days", (int) periodDays);
		return Math.max(1, configured);
	}

	private int minProfiles() {
		return siteConfigService.intValue("benchmark_min_profiles", minComparableProfiles);
	}

	private VisibilityInfo visibility(Profile profile, int effectiveMinProfiles, Instant since, Instant now) {
		List<Ad> ads = adRepository.findByProfile_IdOrderByUpdatedAtDesc(profile.getId());
		Ad activeAd = ads.stream()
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
			comparableProfileIds.remove(profile.getId());
			if (comparableProfileIds.size() >= effectiveMinProfiles) {
				long totalClicks = contactEventRepository.countByProfileIdsAndEventTypeAndOccurredAtAfter(
						comparableProfileIds, CONTACT_CLICK, since);
				benchmarkAverage = round1((double) totalClicks / comparableProfileIds.size());
				benchmarkCount = comparableProfileIds.size();
				benchmarkAvailable = true;
			}
		}
		return new VisibilityInfo(ads, visible, zoneSlug, position, total, benchmarkAverage,
				benchmarkCount, benchmarkAvailable);
	}

	private Counts counts(List<ProfileContactEvent> events) {
		long views = 0;
		long clicks = 0;
		Set<String> visitors = new HashSet<>();
		for (ProfileContactEvent event : events) {
			if (VIEW.equals(event.getEventType())) {
				views += 1;
				visitors.add(visitorKey(event));
			} else if (CONTACT_CLICK.equals(event.getEventType())) {
				clicks += 1;
			}
		}
		long uniqueViews = visitors.size();
		double rate = uniqueViews == 0 ? 0 : round1(clicks * 100.0 / uniqueViews);
		return new Counts(views, uniqueViews, clicks, rate);
	}

	private String visitorKey(ProfileContactEvent event) {
		if (event.getIpHash() != null && !event.getIpHash().isBlank()) {
			return event.getIpHash();
		}
		if (event.getId() != null) {
			return "event-" + event.getId();
		}
		return "event-" + System.identityHashCode(event);
	}

	private Double changePercent(long previous, long current) {
		if (previous == 0) {
			return null;
		}
		return round1((current - previous) * 100.0 / previous);
	}

	private List<PanelAnalyticsOverviewDto.DailyPoint> dailySeries(List<ProfileContactEvent> currentEvents,
			Instant since, Instant now) {
		ZoneId zone = ZoneId.systemDefault();
		LocalDate start = since.atZone(zone).toLocalDate();
		LocalDate end = now.atZone(zone).toLocalDate();
		Map<LocalDate, List<ProfileContactEvent>> byDate = new HashMap<>();
		for (ProfileContactEvent event : currentEvents) {
			LocalDate date = event.getOccurredAt().atZone(zone).toLocalDate();
			byDate.computeIfAbsent(date, key -> new ArrayList<>()).add(event);
		}
		List<PanelAnalyticsOverviewDto.DailyPoint> points = new ArrayList<>();
		for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
			Counts dayCounts = counts(byDate.getOrDefault(date, List.of()));
			points.add(PanelAnalyticsOverviewDto.DailyPoint.builder()
					.date(date.toString())
					.views(dayCounts.views())
					.uniqueViews(dayCounts.uniqueViews())
					.contactClicks(dayCounts.contactClicks())
					.build());
		}
		return points;
	}

	private List<PanelAnalyticsOverviewDto.DemandSlot> weekdayDemand(List<ProfileContactEvent> currentEvents) {
		long[] views = new long[7];
		long[] clicks = new long[7];
		ZoneId zone = ZoneId.systemDefault();
		for (ProfileContactEvent event : currentEvents) {
			DayOfWeek day = event.getOccurredAt().atZone(zone).getDayOfWeek();
			int index = day.getValue() - 1;
			if (VIEW.equals(event.getEventType())) {
				views[index] += 1;
			} else if (CONTACT_CLICK.equals(event.getEventType())) {
				clicks[index] += 1;
			}
		}
		List<PanelAnalyticsOverviewDto.DemandSlot> slots = new ArrayList<>();
		for (int index = 0; index < 7; index += 1) {
			slots.add(PanelAnalyticsOverviewDto.DemandSlot.builder()
					.slot(index)
					.views(views[index])
					.contactClicks(clicks[index])
					.build());
		}
		return slots;
	}

	private List<PanelAnalyticsOverviewDto.DemandSlot> hourDemand(List<ProfileContactEvent> currentEvents) {
		long[] views = new long[24];
		long[] clicks = new long[24];
		ZoneId zone = ZoneId.systemDefault();
		for (ProfileContactEvent event : currentEvents) {
			int hour = event.getOccurredAt().atZone(zone).getHour();
			if (VIEW.equals(event.getEventType())) {
				views[hour] += 1;
			} else if (CONTACT_CLICK.equals(event.getEventType())) {
				clicks[hour] += 1;
			}
		}
		List<PanelAnalyticsOverviewDto.DemandSlot> slots = new ArrayList<>();
		for (int hour = 0; hour < 24; hour += 1) {
			slots.add(PanelAnalyticsOverviewDto.DemandSlot.builder()
					.slot(hour)
					.views(views[hour])
					.contactClicks(clicks[hour])
					.build());
		}
		return slots;
	}

	private List<PanelAnalyticsOverviewDto.AdMetric> adMetrics(List<Ad> ads,
			List<ProfileContactEvent> currentEvents) {
		Map<Long, List<ProfileContactEvent>> byAd = currentEvents.stream()
				.filter(event -> event.getAdId() != null)
				.collect(Collectors.groupingBy(ProfileContactEvent::getAdId));
		return ads.stream().map(ad -> {
			Counts adCounts = counts(byAd.getOrDefault(ad.getId(), List.of()));
			return PanelAnalyticsOverviewDto.AdMetric.builder()
					.adId(ad.getId())
					.title(ad.getTitle())
					.status(ad.getStatus() == null ? null : ad.getStatus().name())
					.views(adCounts.views())
					.uniqueViews(adCounts.uniqueViews())
					.contactClicks(adCounts.contactClicks())
					.contactRate(adCounts.contactRate())
					.build();
		}).toList();
	}

	private PanelAnalyticsOverviewDto.BoostImpact boostImpact(List<ProfileBoost> boosts,
			List<ProfileContactEvent> currentEvents, Instant since, Instant now, int effectivePeriodDays) {
		List<ProfileBoost> currentBoosts = boosts.stream()
				.filter(boost -> boost.getEndsAt().isAfter(since) && boost.getStartsAt().isBefore(now))
				.toList();
		boolean active = boosts.stream()
				.anyMatch(boost -> !boost.getStartsAt().isAfter(now) && boost.getEndsAt().isAfter(now));
		long boostedMillis = 0;
		for (ProfileBoost boost : currentBoosts) {
			Instant start = boost.getStartsAt().isBefore(since) ? since : boost.getStartsAt();
			Instant end = boost.getEndsAt().isAfter(now) ? now : boost.getEndsAt();
			if (end.isAfter(start)) {
				boostedMillis += end.toEpochMilli() - start.toEpochMilli();
			}
		}
		double boostedDays = round1(Math.min(effectivePeriodDays, boostedMillis / MILLIS_PER_DAY));
		if (boostedDays < 0) {
			boostedDays = 0;
		}
		long boostedViews = 0;
		long boostedClicks = 0;
		long nonBoostedViews = 0;
		for (ProfileContactEvent event : currentEvents) {
			boolean inBoost = currentBoosts.stream().anyMatch(boost ->
					!event.getOccurredAt().isBefore(boost.getStartsAt())
							&& event.getOccurredAt().isBefore(boost.getEndsAt()));
			if (VIEW.equals(event.getEventType())) {
				if (inBoost) {
					boostedViews += 1;
				} else {
					nonBoostedViews += 1;
				}
			} else if (CONTACT_CLICK.equals(event.getEventType()) && inBoost) {
				boostedClicks += 1;
			}
		}
		double nonBoostedDays = effectivePeriodDays - boostedDays;
		Double boostedPerDay = boostedDays > 0 ? round1(boostedViews / boostedDays) : null;
		Double nonBoostedPerDay = nonBoostedDays > 0.01 ? round1(nonBoostedViews / nonBoostedDays) : null;
		return PanelAnalyticsOverviewDto.BoostImpact.builder()
				.active(active)
				.boostedDays(boostedDays)
				.boostedViews(boostedViews)
				.boostedContactClicks(boostedClicks)
				.boostedViewsPerDay(boostedPerDay)
				.nonBoostedViewsPerDay(nonBoostedPerDay)
				.build();
	}

	private static double round1(double value) {
		return Math.round(value * 10.0) / 10.0;
	}

	private record Counts(long views, long uniqueViews, long contactClicks, double contactRate) {
	}

	private record VisibilityInfo(List<Ad> ads, boolean visible, String zoneSlug, Integer zonePosition,
			long zoneTotal, Double benchmarkAverageClicks, int benchmarkProfileCount,
			boolean benchmarkAvailable) {
	}
}
