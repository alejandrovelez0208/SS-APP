package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.ProfileReadinessDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProfileReadinessServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdRepository adRepository;

	private ProfileReadinessService service;
	private User user;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new ProfileReadinessService(userRepository, profileRepository, adRepository);

		Account account = new Account();
		account.setIdAccount(10L);
		account.setType(AccountType.INDEPENDENT);
		account.setStatus(AccountStatus.ACTIVE);
		user = new User();
		user.setEmail("owner@test.com");
		user.setEnabled(true);
		user.setEmailVerified(true);
		user.setAccount(account);
		account.setOwner(user);

		profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		profile.setVerificationLevel(ProfileVerificationLevel.AGE_VERIFIED);
		profile.setPhotos(new ArrayList<>());

		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
	}

	@Test
	void withoutAdTheUserIsToldToCreateItAndCompletionIsZero() {
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(1L)).thenReturn(List.of());

		ProfileReadinessDto readiness = service.getReadiness("owner@test.com", 1L);

		assertNull(readiness.getAdId());
		assertEquals(0, readiness.getCompleteness());
		assertTrue(readiness.getBlockers().contains("AD_EXISTS"));
		assertTrue(!readiness.isVisible());
	}

	@Test
	void activeCompleteAdIsVisibleWithOneHundredPercent() {
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(1L)).thenReturn(List.of(completeActiveAd()));

		ProfileReadinessDto readiness = service.getReadiness("owner@test.com", 1L);

		assertEquals(5L, readiness.getAdId());
		assertEquals(100, readiness.getCompleteness());
		assertTrue(readiness.isVisible());
		assertTrue(readiness.getBlockers().isEmpty());
	}

	private Ad completeActiveAd() {
		Ad ad = new Ad();
		ad.setId(5L);
		ad.setTitle("Aviso publico");
		ad.setCity("Medellin");
		ad.setZoneSlug("el-poblado");
		ad.setSummary("Resumen");
		ad.setDescription("Descripcion larga");
		ad.setPriceFrom(new BigDecimal("250000"));
		ad.setAvailableAllDay(true);
		ad.setStatus(AdStatus.ACTIVE);
		ProfilePhoto cover = new ProfilePhoto();
		cover.setId(1L);
		cover.setModerationStatus(ModerationStatus.APPROVED);
		ad.setCoverPhoto(cover);
		AdPhoto adPhoto = new AdPhoto();
		adPhoto.setPhoto(cover);
		ad.setPhotos(new ArrayList<>(List.of(adPhoto)));
		Catalog service = new Catalog();
		service.setId(1L);
		ad.setServices(new HashSet<>(List.of(service)));
		Catalog modality = new Catalog();
		modality.setId(2L);
		ad.setModalities(new HashSet<>(List.of(modality)));
		return ad;
	}
}
