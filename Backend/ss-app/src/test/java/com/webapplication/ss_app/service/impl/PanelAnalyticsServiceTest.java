package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.PanelAnalyticsAccountDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileBoost;
import com.webapplication.ss_app.entity.ProfileContactEvent;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileBoostRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

@ExtendWith(MockitoExtension.class)
class PanelAnalyticsServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdRepository adRepository;
	@Mock
	private ProfileContactEventRepository contactEventRepository;
	@Mock
	private ProfileBoostRepository profileBoostRepository;
	@Mock
	private SubscriptionService subscriptionService;
	@Mock
	private SiteConfigService siteConfigService;

	@InjectMocks
	private PanelAnalyticsService service;

	@Test
	void calculatesDifferentialMetricsForProfile() {
		ReflectionTestUtils.setField(service, "periodDays", 30L);
		ReflectionTestUtils.setField(service, "minComparableProfiles", 2);
		when(siteConfigService.intValue(eq("analytics_period_days"), anyInt())).thenReturn(30);
		when(siteConfigService.intValue(eq("benchmark_min_profiles"), anyInt()))
				.thenAnswer(invocation -> invocation.getArgument(1));

		Account account = new Account();
		account.setIdAccount(10L);
		account.setType(com.webapplication.ss_app.dtos.enums.AccountType.INDEPENDENT);
		account.setStatus(AccountStatus.ACTIVE);
		User user = new User();
		user.setEmail("owner@test.com");
		user.setAccount(account);
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setVerificationLevel(ProfileVerificationLevel.IDENTITY_VERIFIED);

		Ad activeAd = new Ad();
		activeAd.setId(30L);
		activeAd.setProfile(profile);
		activeAd.setTitle("Aviso activo");
		activeAd.setStatus(AdStatus.ACTIVE);
		activeAd.setZoneSlug("el-poblado");
		Ad draftAd = new Ad();
		draftAd.setId(31L);
		draftAd.setProfile(profile);
		draftAd.setTitle("Borrador");
		draftAd.setStatus(AdStatus.DRAFT);

		Instant now = Instant.now();
		List<ProfileContactEvent> events = List.of(
				view(1L, 30L, "a", now.minus(1, ChronoUnit.DAYS)),
				view(2L, 30L, "a", now.minus(2, ChronoUnit.DAYS)),
				view(3L, 30L, "b", now.minus(3, ChronoUnit.DAYS)),
				view(4L, 31L, "c", now.minus(4, ChronoUnit.DAYS)),
				view(5L, 30L, "d", now.minus(5, ChronoUnit.DAYS)),
				click(6L, 30L, "a", now.minus(1, ChronoUnit.DAYS)),
				click(7L, 30L, "b", now.minus(2, ChronoUnit.DAYS)),
				view(8L, 30L, "x", now.minus(35, ChronoUnit.DAYS)),
				click(9L, 30L, "y", now.minus(35, ChronoUnit.DAYS)));
		ProfileBoost boost = new ProfileBoost();
		boost.setProfileId(1L);
		boost.setStartsAt(now.minus(10, ChronoUnit.DAYS));
		boost.setEndsAt(now.plus(2, ChronoUnit.DAYS));

		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(user));
		when(subscriptionService.getForAccount(account))
				.thenReturn(SubscriptionDto.builder().analytics(true).build());
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(1L)).thenReturn(List.of(activeAd, draftAd));
		when(adRepository.findPublicAdIdsByZoneOrdered(eq("el-poblado"), eq(AdStatus.ACTIVE),
				eq(AccountStatus.ACTIVE), any())).thenReturn(List.of(20L, 30L, 40L));
		when(adRepository.findPublicProfileIdsByZoneAndLevel(eq("el-poblado"),
				eq(ProfileVerificationLevel.IDENTITY_VERIFIED), eq(AdStatus.ACTIVE),
				eq(AccountStatus.ACTIVE))).thenReturn(List.of(1L, 2L, 3L));
		when(contactEventRepository.countByProfileIdsAndEventTypeAndOccurredAtAfter(anyCollection(),
				anyString(), any())).thenReturn(10L);
		when(contactEventRepository.findByProfileIdAndOccurredAtAfter(eq(1L), any())).thenReturn(events);
		when(profileBoostRepository.findByProfileIdAndEndsAtAfter(eq(1L), any())).thenReturn(List.of(boost));

		var overview = service.getOverview("owner@test.com", 1L);

		assertTrue(overview.isVisible());
		assertEquals(2, overview.getZonePosition());
		assertEquals(3L, overview.getZoneTotal());
		assertEquals(5L, overview.getViewsLast30Days());
		assertEquals(4L, overview.getUniqueViewsLast30Days());
		assertEquals(2L, overview.getContactClicksLast30Days());
		assertEquals(50.0, overview.getContactRate(), 0.001);
		assertEquals(1L, overview.getPreviousViews());
		assertEquals(1L, overview.getPreviousContactClicks());
		assertEquals(400.0, overview.getViewsChangePercent(), 0.001);
		assertEquals(100.0, overview.getContactClicksChangePercent(), 0.001);
		assertTrue(overview.isBenchmarkAvailable());
		assertEquals(2, overview.getBenchmarkProfileCount());
		assertEquals(5.0, overview.getBenchmarkAverageClicks(), 0.001);
		assertEquals(7, overview.getWeekdayDemand().size());
		assertEquals(24, overview.getHourDemand().size());
		assertEquals(5L, overview.getDailySeries().stream().mapToLong(point -> point.getViews()).sum());
		assertEquals(2, overview.getAds().size());
		assertEquals(4L, overview.getAds().get(0).getViews());
		assertEquals(3L, overview.getAds().get(0).getUniqueViews());
		assertEquals(2L, overview.getAds().get(0).getContactClicks());
		assertTrue(overview.getBoostImpact().isActive());
		assertTrue(overview.getBoostImpact().getBoostedDays() > 0);
		assertNotNull(overview.getBoostImpact().getBoostedViewsPerDay());
	}

	@Test
	void rejectsAnalyticsWhenPlanDoesNotIncludeIt() {
		Account account = new Account();
		account.setIdAccount(10L);
		User user = new User();
		user.setEmail("free@test.com");
		user.setAccount(account);
		when(userRepository.findByEmail("free@test.com")).thenReturn(Optional.of(user));
		when(subscriptionService.getForAccount(account))
				.thenReturn(SubscriptionDto.builder().analytics(false).build());

		assertThrows(BusinessRuleException.class, () -> service.getOverview("free@test.com", 1L));
	}

	@Test
	void returnsConsolidatedAccountRankingForAgency() {
		ReflectionTestUtils.setField(service, "periodDays", 30L);
		ReflectionTestUtils.setField(service, "minComparableProfiles", 3);
		when(siteConfigService.intValue(eq("analytics_period_days"), anyInt())).thenReturn(30);
		when(siteConfigService.intValue(eq("benchmark_min_profiles"), anyInt())).thenReturn(3);

		Account account = new Account();
		account.setIdAccount(10L);
		account.setType(com.webapplication.ss_app.dtos.enums.AccountType.AGENCY);
		User user = new User();
		user.setEmail("agency@test.com");
		user.setAccount(account);
		Profile first = new Profile();
		first.setId(1L);
		first.setAccount(account);
		first.setProfileName("Ava");
		first.setStatus(ProfileStatus.ACTIVE);
		Profile second = new Profile();
		second.setId(2L);
		second.setAccount(account);
		second.setProfileName("Zoe");
		second.setStatus(ProfileStatus.ACTIVE);

		when(userRepository.findByEmail("agency@test.com")).thenReturn(Optional.of(user));
		when(subscriptionService.getForAccount(account))
				.thenReturn(SubscriptionDto.builder().analytics(true).build());
		when(profileRepository.findByAccountIdWithPhotos(10L)).thenReturn(List.of(first, second));
		when(contactEventRepository.findByProfileIdInAndOccurredAtAfter(anyCollection(), any()))
				.thenReturn(List.of());
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(1L)).thenReturn(List.of());
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(2L)).thenReturn(List.of());
		when(profileBoostRepository.findByProfileIdAndEndsAtAfter(eq(1L), any())).thenReturn(List.of());
		when(profileBoostRepository.findByProfileIdAndEndsAtAfter(eq(2L), any())).thenReturn(List.of());

		PanelAnalyticsAccountDto response = service.getAccountOverview("agency@test.com");

		assertTrue(response.isAnalyticsEnabled());
		assertEquals(2, response.getProfiles().size());
		assertEquals(1, response.getProfiles().get(0).getRank());
		assertEquals(2, response.getProfiles().get(1).getRank());
		assertEquals("Ava", response.getProfiles().get(0).getProfileName());
	}

	private ProfileContactEvent view(Long id, Long adId, String ipHash, Instant occurredAt) {
		return event(id, adId, "VIEW", ipHash, occurredAt);
	}

	private ProfileContactEvent click(Long id, Long adId, String ipHash, Instant occurredAt) {
		return event(id, adId, "CONTACT_CLICK", ipHash, occurredAt);
	}

	private ProfileContactEvent event(Long id, Long adId, String type, String ipHash, Instant occurredAt) {
		ProfileContactEvent event = new ProfileContactEvent();
		event.setId(id);
		event.setProfileId(1L);
		event.setAdId(adId);
		event.setEventType(type);
		event.setIpHash(ipHash);
		event.setOccurredAt(occurredAt);
		return event;
	}
}
