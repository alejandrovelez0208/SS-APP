package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdSlugHistory;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVideoRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PublicAdServiceTest {

	@Mock
	private AdRepository adRepository;
	@Mock
	private AdSlugHistoryRepository adSlugHistoryRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private ProfileContactEventRepository contactEventRepository;
	@Mock
	private ProfileReportRepository profileReportRepository;
	@Mock
	private ProfileVideoRepository profileVideoRepository;

	@InjectMocks
	private PublicAdService service;

	@Test
	void oldSlugResolvesTheCanonicalAdThroughHistory() {
		Ad ad = activeAd();
		AdSlugHistory history = new AdSlugHistory();
		history.setProfileId(1L);
		history.setAdId(5L);
		history.setOldSlug("aviso-viejo");

		when(adRepository.findBySlugWithDetails("aviso-viejo")).thenReturn(Optional.empty());
		when(adSlugHistoryRepository.findFirstByOldSlugOrderByCreatedAtDesc("aviso-viejo"))
				.thenReturn(Optional.of(history));
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());
		when(profileVideoRepository.findFirstByProfile_IdAndModerationStatusOrderByCreatedAtDesc(
				org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any()))
				.thenReturn(Optional.empty());

		PublicProfileDetailDto detail = service.getBySlug("aviso-viejo");

		assertEquals("aviso-nuevo", detail.getSlug());
		assertEquals(5L, detail.getAdId());
		assertEquals("Aviso publico", detail.getProfileName());
	}

	@Test
	void pausedAdIsNotFoundPublicly() {
		Ad ad = activeAd();
		ad.setStatus(AdStatus.PAUSED);
		when(adRepository.findBySlugWithDetails("aviso-nuevo")).thenReturn(Optional.of(ad));

		assertThrows(ResourceNotFoundException.class, () -> service.getBySlug("aviso-nuevo"));
	}

	@Test
	void publicDetailCalculatesAgeFromBirthDateAndNeverExposesBirthDate() {
		Ad ad = activeAd();
		ad.getProfile().setBirthDate(java.time.LocalDate.now().minusYears(27));
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());

		PublicProfileDetailDto detail = service.getById(5L);

		assertEquals(27, detail.getAge());
		assertEquals(false, java.util.Arrays.stream(PublicProfileDetailDto.class.getDeclaredFields())
				.anyMatch(field -> field.getName().equalsIgnoreCase("birthDate")));
	}

	private Ad activeAd() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEnabled(true);
		account.setOwner(owner);

		Profile profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setVerificationLevel(ProfileVerificationLevel.AGE_VERIFIED);

		Ad ad = new Ad();
		ad.setId(5L);
		ad.setProfile(profile);
		ad.setTitle("Aviso publico");
		ad.setSlug("aviso-nuevo");
		ad.setStatus(AdStatus.ACTIVE);
		ad.setCity("Medellin");
		ad.setZoneSlug("el-poblado");
		ad.setCurrency("COP");
		return ad;
	}
}
