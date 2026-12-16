package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.Orientation;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileResponse;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.CatalogRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

@ExtendWith(MockitoExtension.class)
class ProfileServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private CatalogRepository catalogRepository;

	@Mock
	private R2Service r2Service;

	@Mock
	private SubscriptionService subscriptionService;

	@Mock
	private ZoneRepository zoneRepository;

	@Mock
	private FunnelService funnelService;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository adSlugHistoryRepository;

	private ProfileServiceImpl service;

	private User user;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new ProfileServiceImpl(userRepository, profileRepository, catalogRepository, r2Service,
				subscriptionService, zoneRepository, funnelService, adSlugHistoryRepository);

		Account account = new Account();
		account.setIdAccount(10L);
		account.setUserName("Ava");
		account.setType(AccountType.INDEPENDENT);
		account.setStatus(AccountStatus.ACTIVE);

		user = new User();
		user.setEmail("ava@test.com");
		user.setEmailVerified(true);
		user.setAccount(account);

		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
		profile.setGender(Gender.FEMALE);
		profile.setAge(27);
		profile.setCity("Medellín");
		profile.setCountry("Colombia");
		profile.setCurrency("COP");
		profile.setStatus(ProfileStatus.DRAFT);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);

		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findFirstByAccount_IdAccount(10L)).thenReturn(Optional.of(profile));
	}

	@Test
	void returnsTheCurrentProfile() {
		ProfileResponse response = service.getMyProfile("ava@test.com");

		assertEquals(2L, response.getId());
		assertEquals("Ava", response.getProfileName());
		assertEquals("Medellín", response.getCity());
	}

	@Test
	void updatesProfileFields() {
		ProfileUpdateRequest request = new ProfileUpdateRequest();
		request.setProfileName("  Ava Updated  ");
		request.setAboutShort("Short bio");
		request.setBasicRate(BigDecimal.valueOf(300000));
		request.setAvailableAllDay(true);

		when(profileRepository.save(profile)).thenReturn(profile);

		ProfileResponse response = service.updateMyProfile("ava@test.com", request);

		assertEquals("Ava Updated", response.getProfileName());
		assertEquals("Short bio", response.getAboutShort());
		assertEquals(BigDecimal.valueOf(300000), response.getBasicRate());
		assertEquals(true, response.isAvailableAllDay());
	}

	@Test
	void changingAdTitleRegeneratesSlugAndStoresHistory() {
		profile.setAdTitle("Rosita");
		profile.setAdSlug("rosita-1");
		ProfileUpdateRequest request = new ProfileUpdateRequest();
		request.setAdTitle("Nuevo titulo");
		when(profileRepository.existsByAdSlugAndIdNot("nuevo-titulo", 2L)).thenReturn(false);
		when(profileRepository.save(profile)).thenAnswer(invocation -> invocation.getArgument(0));

		ProfileResponse response = service.updateMyProfile("ava@test.com", request);

		assertEquals("Nuevo titulo", response.getAdTitle());
		assertEquals("nuevo-titulo", response.getAdSlug());
		org.mockito.Mockito.verify(adSlugHistoryRepository)
				.save(any(com.webapplication.ss_app.entity.AdSlugHistory.class));
	}

	@Test
	void rejectsCitiesThatAreNotActiveCatalogs() {
		ProfileUpdateRequest request = new ProfileUpdateRequest();
		request.setCity("Unknown City");
		when(catalogRepository.existsByCatalogTypeAndNameIgnoreCaseAndActiveTrue(CatalogType.CITY, "Unknown City"))
				.thenReturn(false);

		assertThrows(BusinessRuleException.class, () -> service.updateMyProfile("ava@test.com", request));
	}

	@Test
	void rejectsCompletingAnIncompleteProfile() {
		assertThrows(BusinessRuleException.class, () -> service.completeMyProfile("ava@test.com"));
	}

	@Test
	void completesAndActivatesAReadyProfile() {
		profile.setVerificationLevel(
				com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);
		profile.setHeightCm(170);
		profile.setWeightKg(58);
		profile.setOrientation(Orientation.HETEROSEXUAL);
		profile.setPhoneNumber("3000000000");
		profile.setBasicRate(BigDecimal.valueOf(250000));
		profile.setScheduleFrom(LocalTime.of(9, 0));
		profile.setScheduleTo(LocalTime.of(18, 0));

		Catalog serviceCatalog = new Catalog();
		serviceCatalog.setId(1L);
		serviceCatalog.setName("Dinner");
		profile.setServices(new java.util.HashSet<>(java.util.Set.of(serviceCatalog)));

		Catalog channelCatalog = new Catalog();
		channelCatalog.setId(2L);
		channelCatalog.setName("WhatsApp");
		profile.setChannels(new java.util.HashSet<>(java.util.Set.of(channelCatalog)));

		when(profileRepository.save(profile)).thenReturn(profile);

		ProfileResponse response = service.completeMyProfile("ava@test.com");

		assertEquals(ProfileStatus.ACTIVE, response.getStatus());
		assertEquals(true, response.isComplete());
	}

	@Test
	void rejectsPublishingWithoutAgeVerification() {
		assertThrows(BusinessRuleException.class,
				() -> service.updateMyProfileStatus("ava@test.com", ProfileStatus.ACTIVE));
	}

	@Test
	void onlyAllowsActiveOrPausedFromThePanel() {
		assertThrows(BusinessRuleException.class,
				() -> service.updateMyProfileStatus("ava@test.com", ProfileStatus.DRAFT));

		when(profileRepository.save(any(Profile.class))).thenReturn(profile);
		ProfileResponse response = service.updateMyProfileStatus("ava@test.com", ProfileStatus.PAUSED);

		assertEquals(ProfileStatus.PAUSED, response.getStatus());
	}

	@Test
	void marksNewProfilesAsPendingModerationPhotos() throws Exception {
		profile.setPhotos(new java.util.ArrayList<>());
		when(profileRepository.save(profile)).thenReturn(profile);

		org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
				"file", "photo.jpg", "image/jpeg", imageBytes());

		when(r2Service.uploadFile(file)).thenReturn("uploads/photo.jpg");

		ProfileResponse response = service.addMyPhoto("ava@test.com", file);

		assertEquals(1, response.getPhotos().size());
		assertEquals(com.webapplication.ss_app.dtos.enums.ModerationStatus.PENDING,
				response.getPhotos().get(0).getModerationStatus());
	}

	private byte[] imageBytes() throws Exception {
		BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", output);
		return output.toByteArray();
	}
}
