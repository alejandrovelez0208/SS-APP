package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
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
	private FunnelService funnelService;
	@Mock
	private AdService adService;

	private ProfileServiceImpl service;
	private User user;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new ProfileServiceImpl(userRepository, profileRepository, catalogRepository, r2Service,
				subscriptionService, funnelService, adService);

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
		profile.setBirthDate(LocalDate.now().minusYears(27));
		profile.setCountry("Colombia");
		profile.setStatus(ProfileStatus.DRAFT);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);

		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findFirstByAccount_IdAccount(10L)).thenReturn(Optional.of(profile));
	}

	@Test
	void returnsTheCurrentProfileWithCalculatedAge() {
		ProfileResponse response = service.getMyProfile("ava@test.com");

		assertEquals(2L, response.getId());
		assertEquals("Ava", response.getProfileName());
		assertEquals(27, response.getAge());
	}

	@Test
	void updatesProfileFieldsAndKeepsAdFieldsOutOfProfile() {
		ProfileUpdateRequest request = new ProfileUpdateRequest();
		request.setProfileName("  Ava Updated  ");
		request.setHairColor("Brown");
		request.setHeightCm(170);
		request.setWeightKg(58);
		request.setOrientation(Orientation.HETEROSEXUAL);
		request.setBustCm(90);
		request.setNationality("  Argentina  ");
		request.setContactInstructions("  Llamadas solo después de 6 p. m.  ");

		when(profileRepository.save(profile)).thenReturn(profile);

		ProfileResponse response = service.updateMyProfile("ava@test.com", request);

		assertEquals("Ava Updated", response.getProfileName());
		assertEquals("Brown", response.getHairColor());
		assertEquals(170, response.getHeightCm());
		assertEquals(90, response.getBustCm());
		assertEquals("Argentina", response.getNationality());
		assertEquals("Llamadas solo después de 6 p. m.", response.getContactInstructions());
		assertEquals("Colombia", response.getCountry());
	}

	@Test
	void rejectsBirthDateUnderEighteen() {
		ProfileUpdateRequest request = new ProfileUpdateRequest();
		request.setBirthDate(LocalDate.now().minusYears(16));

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

		Catalog channelCatalog = new Catalog();
		channelCatalog.setId(2L);
		channelCatalog.setName("WhatsApp");
		profile.setChannels(new HashSet<>(Set.of(channelCatalog)));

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
		org.mockito.Mockito.verify(adService).pauseAllForProfile(2L);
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

	@Test
	void newProfileHasNoAdFieldsNorBirthDatePublicLeak() {
		ProfileResponse response = service.getMyProfile("ava@test.com");

		assertNull(response.getPhotos().isEmpty() ? null : response.getPhotos());
		assertNotNull(response.getBirthDate());
		assertEquals(27, response.getAge());
	}

	private byte[] imageBytes() throws Exception {
		BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", output);
		return output.toByteArray();
	}
}
