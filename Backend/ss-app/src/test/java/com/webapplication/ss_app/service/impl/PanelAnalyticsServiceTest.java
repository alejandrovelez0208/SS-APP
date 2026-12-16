package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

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
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
class PanelAnalyticsServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private ProfileContactEventRepository contactEventRepository;

	@InjectMocks
	private PanelAnalyticsService service;

	@Test
	void calculatesZonePositionAndAnonymousBenchmark() {
		ReflectionTestUtils.setField(service, "periodDays", 30L);
		ReflectionTestUtils.setField(service, "minComparableProfiles", 2);

		Account account = new Account();
		account.setIdAccount(10L);
		User user = new User();
		user.setEmail("owner@test.com");
		user.setAccount(account);
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		profile.setZoneSlug("el-poblado");
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setAdStatus(AdStatus.ACTIVE);
		profile.setVerificationLevel(ProfileVerificationLevel.IDENTITY_VERIFIED);

		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.findPublicProfileIdsByZoneOrdered(eq("el-poblado"),
				eq(ProfileStatus.ACTIVE), eq(AccountStatus.ACTIVE), any()))
				.thenReturn(List.of(2L, 1L, 3L));
		when(profileRepository.findPublicProfileIdsByZoneAndLevel(eq("el-poblado"),
				eq(ProfileVerificationLevel.IDENTITY_VERIFIED), eq(ProfileStatus.ACTIVE),
				eq(AccountStatus.ACTIVE))).thenReturn(List.of(1L, 2L, 3L));
		when(contactEventRepository.countByProfileIdsAndEventTypeAndOccurredAtAfter(anyCollection(),
				anyString(), any())).thenReturn(10L);
		when(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtAfter(eq(1L), eq("VIEW"), any()))
				.thenReturn(5L);
		when(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtAfter(eq(1L),
				eq("CONTACT_CLICK"), any())).thenReturn(7L);

		var overview = service.getOverview("owner@test.com", 1L);

		assertTrue(overview.isVisible());
		assertEquals(2, overview.getZonePosition());
		assertEquals(3L, overview.getZoneTotal());
		assertEquals(5L, overview.getViewsLast30Days());
		assertEquals(7L, overview.getContactClicksLast30Days());
		assertTrue(overview.isBenchmarkAvailable());
		assertEquals(2, overview.getBenchmarkProfileCount());
		assertEquals(5.0, overview.getBenchmarkAverageClicks(), 0.001);
	}
}
