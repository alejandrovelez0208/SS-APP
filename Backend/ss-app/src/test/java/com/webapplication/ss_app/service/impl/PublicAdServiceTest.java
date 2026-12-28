package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.AdSlugHistory;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileContactEvent;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfilePhotoRepository;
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
	@Mock
	private ProfilePhotoRepository profilePhotoRepository;
	@Mock
	private SiteConfigService siteConfigService;

	@InjectMocks
	private PublicAdService service;

	@BeforeEach
	void setUpSiteConfig() {
		when(siteConfigService.valueOr(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(1));
		when(siteConfigService.longValue(anyString(), anyLong())).thenAnswer(invocation -> invocation.getArgument(1));
	}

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
	void activeAdWithoutZoneOrApprovedCoverIsNotFoundPublicly() {
		Ad noZone = activeAd();
		noZone.setZoneSlug(null);
		when(adRepository.findBySlugWithDetails("aviso-nuevo")).thenReturn(Optional.of(noZone));
		assertThrows(ResourceNotFoundException.class, () -> service.getBySlug("aviso-nuevo"));

		Ad noCover = activeAd();
		noCover.setCoverPhoto(null);
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(noCover));
		assertThrows(ResourceNotFoundException.class, () -> service.getById(5L));

		Ad pendingCover = activeAd();
		pendingCover.getCoverPhoto().setModerationStatus(com.webapplication.ss_app.dtos.enums.ModerationStatus.PENDING);
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(pendingCover));
		assertThrows(ResourceNotFoundException.class, () -> service.getById(5L));
	}

	@Test
	void publicDetailCalculatesAgeFromBirthDateAndNeverExposesBirthDate() {
		Ad ad = activeAd();
		ad.getProfile().setBirthDate(java.time.LocalDate.now().minusYears(27));
		ad.getProfile().setContactInstructions("Llamadas solo después de 6 p. m.");
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());

		PublicProfileDetailDto detail = service.getById(5L);

		assertEquals(27, detail.getAge());
		assertEquals("Llamadas solo después de 6 p. m.", detail.getContactInstructions());
		assertEquals(false, java.util.Arrays.stream(PublicProfileDetailDto.class.getDeclaredFields())
				.anyMatch(field -> field.getName().equalsIgnoreCase("birthDate")));
	}

	@Test
	void publicDetailExposesProfileAliasAndAllApprovedProfilePhotos() {
		Ad ad = activeAd();
		ad.getProfile().setProfileName("Sofia");
		ad.getCoverPhoto().setUrl("/uploads/cover.jpg");
		ProfilePhoto selected = new ProfilePhoto();
		selected.setId(10L);
		selected.setUrl("/uploads/selected.jpg");
		selected.setSortOrder(0);
		selected.setPhotosVerified(true);
		AdPhoto link = new AdPhoto();
		link.setAd(ad);
		link.setPhoto(selected);
		link.setSortOrder(0);
		ad.getPhotos().add(link);
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());

		PublicProfileDetailDto detail = service.getById(5L);

		assertEquals("Sofia", detail.getProfileAlias());
		assertEquals("Aviso publico", detail.getProfileName());
		assertEquals("/uploads/cover.jpg", detail.getCoverUrl());
		assertEquals(1L, detail.getCoverPhotoId());
		assertEquals(1, detail.getPhotos().size());
		assertEquals("/uploads/selected.jpg", detail.getPhotos().get(0).getUrl());
	}

	@Test
	void profileShowcaseReturnsAllApprovedPublicPhotosAndSafeProfileInfo() {
		Ad ad = activeAd();
		Profile profile = ad.getProfile();
		profile.setProfileName("Sofia");
		profile.setHairColor("Brown");
		profile.setHeightCm(170);
		profile.setWeightKg(58);
		profile.setPhoneNumber("3000000000");
		profile.setContactInstructions("Llamadas después de 6 p. m.");
		ProfilePhoto first = new ProfilePhoto();
		first.setId(1L);
		first.setUrl("/uploads/cover.jpg");
		first.setSortOrder(0);
		first.setPrimaryPhoto(true);
		first.setPhotosVerified(true);
		ProfilePhoto second = new ProfilePhoto();
		second.setId(2L);
		second.setUrl("/uploads/extra.jpg");
		second.setSortOrder(1);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(adRepository.findByProfile_IdAndStatus(1L, AdStatus.ACTIVE)).thenReturn(List.of(ad));
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());
		when(profilePhotoRepository
				.findByProfile_IdAndModerationStatusAndVisibilityOrderByPrimaryPhotoDescSortOrderAscIdAsc(
						1L, com.webapplication.ss_app.dtos.enums.ModerationStatus.APPROVED,
						com.webapplication.ss_app.dtos.enums.PhotoVisibility.PUBLIC))
				.thenReturn(List.of(first, second));

		var showcase = service.getProfileShowcase(1L);

		assertEquals("Sofia", showcase.getProfileAlias());
		assertEquals(2, showcase.getPhotos().size());
		assertTrue(showcase.getPhotos().get(0).isCover());
		assertTrue(showcase.getPhotos().get(0).isPhotosVerified());
		assertEquals("/uploads/extra.jpg", showcase.getPhotos().get(1).getUrl());
		assertEquals("Brown", showcase.getHairColor());
		assertEquals(170, showcase.getHeightCm());
		assertEquals("Llamadas después de 6 p. m.", showcase.getContactInstructions());
		assertEquals(false, java.util.Arrays.stream(
				com.webapplication.ss_app.dtos.response.PublicProfileShowcaseDto.class.getDeclaredFields())
				.anyMatch(field -> field.getName().equalsIgnoreCase("birthDate")
						|| field.getName().equalsIgnoreCase("phoneNumber")));
	}

	@Test
	void galleryOpenRecordsAnonymousGalleryEvent() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		Ad ad = activeAd();
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));

		service.recordGalleryOpen(5L, "1.2.3.4", "test-agent");

		ArgumentCaptor<ProfileContactEvent> eventCaptor = ArgumentCaptor.forClass(ProfileContactEvent.class);
		verify(contactEventRepository).save(eventCaptor.capture());
		assertEquals("GALLERY_OPEN", eventCaptor.getValue().getEventType());
		assertEquals(5L, eventCaptor.getValue().getAdId());
		assertEquals(1L, eventCaptor.getValue().getProfileId());
	}

	@Test
	void excludesKnownBotUserAgentFromMetrics() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		Ad ad = activeAd();
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));

		service.recordView(5L, "1.2.3.4", "Mozilla/5.0 compatible; Googlebot/2.1");

		verify(contactEventRepository, org.mockito.Mockito.never()).save(any());
	}

	@Test
	void excludesAuthenticatedAdminFromMetrics() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		Ad ad = activeAd();
		User admin = new User();
		admin.setEmail("admin@test.com");
		admin.setRole(com.webapplication.ss_app.dtos.enums.Role.ADMIN);
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));

		service.recordView(5L, "1.2.3.4", "Mozilla/5.0", "admin@test.com");

		verify(contactEventRepository, org.mockito.Mockito.never()).save(any());
	}

	@Test
	void excludesOwnerAccountFromOwnAdMetrics() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		Ad ad = activeAd();
		User owner = ad.getProfile().getAccount().getOwner();
		owner.setEmail("owner@test.com");
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(owner));

		service.recordView(5L, "1.2.3.4", "Mozilla/5.0", "owner@test.com");

		verify(contactEventRepository, org.mockito.Mockito.never()).save(any());
	}

	@Test
	void anonymousVisitorStillRecordsMetrics() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		Ad ad = activeAd();
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));
		when(contactEventRepository.countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(
				any(), any(), any(), any())).thenReturn(0L);

		service.recordView(5L, "1.2.3.4", "Mozilla/5.0");

		verify(contactEventRepository).save(any(ProfileContactEvent.class));
	}

	@Test
	void profileContactRedirectsToWhatsappUsingPublicActiveAd() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "viewRateLimit", 120);
		org.springframework.test.util.ReflectionTestUtils.setField(service, "contactRateLimit", 30);
		Ad ad = activeAd();
		ad.getProfile().setPhoneCountryCode("+57");
		ad.getProfile().setPhoneNumber("3000000000");
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(ad.getProfile()));
		when(adRepository.findByProfile_IdAndStatus(1L, AdStatus.ACTIVE)).thenReturn(List.of(ad));
		when(adRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(ad));

		String target = service.recordProfileContact(1L, "1.2.3.4", "test-agent", "WHATSAPP");

		assertTrue(target.startsWith("https://wa.me/573000000000"));
		verify(contactEventRepository).save(any(ProfileContactEvent.class));
	}

	private Ad activeAd() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEnabled(true);
		account.setOwner(owner);
		owner.setAccount(account);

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
		com.webapplication.ss_app.entity.ProfilePhoto cover = new com.webapplication.ss_app.entity.ProfilePhoto();
		cover.setId(1L);
		cover.setModerationStatus(com.webapplication.ss_app.dtos.enums.ModerationStatus.APPROVED);
		ad.setCoverPhoto(cover);
		return ad;
	}
}
