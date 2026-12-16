package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.MediaType;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;

@ExtendWith(MockitoExtension.class)
class PublicProfileServiceImplTest {

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository adSlugHistoryRepository;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.UserRepository userRepository;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository contactEventRepository;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository profileReportRepository;

	@Mock
	private com.webapplication.ss_app.repositories.interfaz.ProfileVideoRepository profileVideoRepository;

	@InjectMocks
	private PublicProfileServiceImpl service;

	@Test
	void onlyExposesApprovedAndPublicPhotos() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);

		User owner = new User();
		owner.setEnabled(true);
		account.setOwner(owner);

		Profile profile = new Profile();
		profile.setId(1L);
		profile.setProfileName("Ava");
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setAdStatus(com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.IDENTITY_VERIFIED);
		profile.setCurrency("COP");
		profile.setPhotos(List.of(
				photo(1L, ModerationStatus.APPROVED, PhotoVisibility.PUBLIC, true),
				photo(2L, ModerationStatus.PENDING, PhotoVisibility.PUBLIC, false),
				photo(3L, ModerationStatus.REJECTED, PhotoVisibility.PUBLIC, false),
				photo(4L, ModerationStatus.APPROVED, PhotoVisibility.PRIVATE, false)));

		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.findServicesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findDeparturesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findModalitiesByProfileId(1L)).thenReturn(List.of());

		PublicProfileDetailDto detail = service.getById(1L);

		assertEquals(1, detail.getPhotos().size());
		assertEquals(1L, detail.getPhotos().get(0).getId());
		assertTrue(detail.getPhotos().get(0).isPhotosVerified());
	}

	@Test
	void publicDetailUsesAdTitleAndAdSlugInsteadOfRealName() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEnabled(true);
		account.setOwner(owner);

		Profile profile = new Profile();
		profile.setId(1L);
		profile.setProfileName("Nombre real");
		profile.setAdTitle("Aviso publico");
		profile.setAdSlug("aviso-publico");
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setAdStatus(com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);
		profile.setCurrency("COP");

		when(profileRepository.findByAdSlugWithDetails("aviso-publico")).thenReturn(Optional.of(profile));
		when(profileRepository.findServicesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findDeparturesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findModalitiesByProfileId(1L)).thenReturn(List.of());

		PublicProfileDetailDto detail = service.getBySlug("aviso-publico");

		assertEquals("Aviso publico", detail.getProfileName());
		assertEquals("aviso-publico", detail.getSlug());
		assertEquals(0, detail.getPhotos().size());
	}

	@Test
	void draftAdIsNotFoundPublicly() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEnabled(true);
		account.setOwner(owner);
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setProfileName("Borrador");
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.DRAFT);
		profile.setAdStatus(com.webapplication.ss_app.dtos.enums.AdStatus.DRAFT);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);

		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));

		org.junit.jupiter.api.Assertions.assertThrows(
				com.webapplication.ss_app.exception.ResourceNotFoundException.class, () -> service.getById(1L));
	}

	@Test
	void activatingAvailableNowRequiresPublicProfileAndSetsExpiry() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "availableNowTtlMinutes", 120L);
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEmail("owner@test.com");
		owner.setEnabled(true);
		account.setOwner(owner);
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setProfileName("Aviso");
		profile.setAccount(account);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setAdStatus(com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);
		owner.setAccount(account);

		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(owner));
		when(profileRepository.save(profile)).thenReturn(profile);

		var result = service.setAvailableNow("owner@test.com", 1L, true);

		assertTrue(result.isAvailableNow());
		org.junit.jupiter.api.Assertions.assertNotNull(result.getAvailableNowUntil());
		org.junit.jupiter.api.Assertions.assertTrue(result.getAvailableNowUntil().isAfter(java.time.Instant.now()));
	}

	@Test
	void whatsappContactRedirectsWithPrefilledMessage() {
		org.springframework.test.util.ReflectionTestUtils.setField(service, "brandName", "SweetScort");
		org.springframework.test.util.ReflectionTestUtils.setField(service, "whatsappMessageTemplate",
				"Hola, vi tu perfil en {brand}, ¿estás disponible?");
		org.springframework.test.util.ReflectionTestUtils.setField(service, "contactRateLimit", 30L);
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
		profile.setAdStatus(com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE);
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);
		profile.setPhoneCountryCode("+57");
		profile.setPhoneNumber("3000000000");

		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(contactEventRepository.countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(
				org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenReturn(0L);

		String target = service.recordContact(1L, "127.0.0.1", "test", "WHATSAPP");

		assertTrue(target.startsWith("https://wa.me/573000000000?text="));
		org.mockito.Mockito.verify(contactEventRepository).save(any());
	}

	private ProfilePhoto photo(Long id, ModerationStatus moderation, PhotoVisibility visibility, boolean primary) {
		ProfilePhoto photo = new ProfilePhoto();
		photo.setId(id);
		photo.setUrl("/api/images/" + id);
		photo.setMediaType(MediaType.IMAGE);
		photo.setModerationStatus(moderation);
		photo.setVisibility(visibility);
		photo.setPrimaryPhoto(primary);
		photo.setSortOrder(id.intValue());
		photo.setPhotosVerified(id == 1L);
		return photo;
	}
}
