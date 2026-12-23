package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.AdRequest;
import com.webapplication.ss_app.dtos.response.AdResponseDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.Zone;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.AdSlugHistoryRepository;
import com.webapplication.ss_app.repositories.interfaz.CatalogRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdServiceTest {

	@Mock
	private AdRepository adRepository;
	@Mock
	private AdSlugHistoryRepository adSlugHistoryRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private CatalogRepository catalogRepository;
	@Mock
	private ZoneRepository zoneRepository;
	@Mock
	private SubscriptionService subscriptionService;

	private AdService service;
	private User user;
	private Account account;
	private Profile profile;
	private ProfilePhoto approvedPhoto;
	private ProfilePhoto pendingPhoto;

	@BeforeEach
	void setUp() {
		service = new AdService(adRepository, adSlugHistoryRepository, profileRepository, userRepository,
				catalogRepository, zoneRepository, subscriptionService);
		ReflectionTestUtils.setField(service, "maxDraftsPerAccount", 10);
		ReflectionTestUtils.setField(service, "requireReview", true);
		Zone activeZone = new Zone();
		activeZone.setId(1L);
		activeZone.setSlug("el-poblado");
		activeZone.setActive(true);
		when(zoneRepository.findBySlugAndActiveTrue(anyString())).thenReturn(Optional.of(activeZone));

		account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		user = new User();
		user.setEmail("owner@test.com");
		user.setEnabled(true);
		user.setAccount(account);
		account.setOwner(user);

		profile = new Profile();
		profile.setId(2L);
		profile.setProfileName("Ava");
		profile.setAccount(account);
		profile.setVerificationLevel(
				com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);

		approvedPhoto = photo(1L, ModerationStatus.APPROVED);
		pendingPhoto = photo(2L, ModerationStatus.PENDING);
		profile.setPhotos(new ArrayList<>(List.of(approvedPhoto, pendingPhoto)));

		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));
		when(adRepository.save(any(Ad.class))).thenAnswer(inv -> {
			Ad ad = inv.getArgument(0);
			if (ad.getId() == null) {
				ad.setId(99L);
			}
			return ad;
		});
	}

	private ProfilePhoto photo(Long id, ModerationStatus status) {
		ProfilePhoto photo = new ProfilePhoto();
		photo.setId(id);
		photo.setModerationStatus(status);
		return photo;
	}

	private Ad draftAd() {
		Ad ad = new Ad();
		ad.setId(5L);
		ad.setProfile(profile);
		ad.setTitle("Aviso");
		ad.setSlug("aviso");
		ad.setStatus(AdStatus.DRAFT);
		ad.setCity("Medellín");
		ad.setZoneSlug("el-poblado");
		ad.setPriceFrom(BigDecimal.valueOf(250000));
		ad.setCurrency("COP");
		ad.setCoverPhoto(approvedPhoto);
		AdPhoto link = new AdPhoto();
		link.setAd(ad);
		link.setPhoto(approvedPhoto);
		link.setSortOrder(0);
		ad.getPhotos().add(link);
		return ad;
	}

	@Test
	void rejectsCreatingWhenTenDraftsAlreadyExist() {
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.DRAFT)).thenReturn(10L);
		AdRequest request = new AdRequest();
		request.setTitle("Nuevo");

		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> service.createDraft("owner@test.com", 2L, request));
		assertEquals("Máximo 10 borradores por cuenta", ex.getMessage());
	}

	@Test
	void rejectsCreatingAdWhenProfileHasNoPublicAlias() {
		profile.setProfileName("   ");
		AdRequest request = new AdRequest();
		request.setTitle("Nuevo");

		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> service.createDraft("owner@test.com", 2L, request));
		assertEquals("El perfil necesita un alias público antes de crear un anuncio", ex.getMessage());
	}

	@Test
	void freePlanRejectsFourthActiveAd() {
		ReflectionTestUtils.setField(service, "requireReview", false);
		Ad ad = draftAd();
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(3L);

		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> service.publish("owner@test.com", 5L));
		assertEquals("Tu plan permite hasta 3 anuncios activos", ex.getMessage());
	}

	@Test
	void rejectsSecondActiveAdInSameZoneForSameProfile() {
		ReflectionTestUtils.setField(service, "requireReview", false);
		Ad ad = draftAd();
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(2L, AdStatus.ACTIVE, "Medellín", "el-poblado", 5L))
				.thenReturn(1L);

		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> service.publish("owner@test.com", 5L));
		assertEquals("Ya tienes un anuncio activo en esta zona para este perfil", ex.getMessage());
	}

	@Test
	void rejectsPublishingWithDuplicateCoverAndZone() {
		ReflectionTestUtils.setField(service, "requireReview", false);
		Ad ad = draftAd();
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(2L, AdStatus.ACTIVE, "Medellín", "el-poblado", 5L))
				.thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(10L, AdStatus.ACTIVE, 1L, "Medellín",
				"el-poblado", 5L)).thenReturn(1L);

		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> service.publish("owner@test.com", 5L));
		assertEquals("Ya existe un anuncio activo con la misma portada y zona", ex.getMessage());
	}

	@Test
	void publishingVerifiedProfileWithApprovedPhotosGoesDirectlyToActive() {
		Ad ad = draftAd();
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);

		AdResponseDto response = service.publish("owner@test.com", 5L);

		assertEquals("ACTIVE", response.getStatus());
	}

	@Test
	void pendingReviewAdStuckCanBeActivatedOnPublishWhenAutoApprovable() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.PENDING_REVIEW);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);

		AdResponseDto response = service.publish("owner@test.com", 5L);

		assertEquals("ACTIVE", response.getStatus());
	}

	@Test
	void publishingAdInHiddenZoneIsRejected() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.PENDING_REVIEW);
		ad.setZoneSlug("laureles-estadio");
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(zoneRepository.findBySlugAndActiveTrue("laureles-estadio")).thenReturn(Optional.empty());

		BusinessRuleException error = assertThrows(BusinessRuleException.class,
				() -> service.publish("owner@test.com", 5L));

		assertEquals("La zona seleccionada no está disponible", error.getMessage());
	}

	@Test
	void editingAnActiveAdKeepsItActiveWhenVerifiedAndPhotosApproved() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.ACTIVE);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		AdRequest request = new AdRequest();
		request.setTitle("Nuevo titulo");
		when(adRepository.existsBySlugAndIdNot("nuevo-titulo", 5L)).thenReturn(false);

		AdResponseDto response = service.update("owner@test.com", 5L, request);

		assertEquals("ACTIVE", response.getStatus());
		assertEquals("Nuevo titulo", response.getTitle());
	}

	@Test
	void rejectedAdCanBeCorrectedAndResent() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.REJECTED);
		ad.setModerationReason("Foto borrosa");
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		AdRequest request = new AdRequest();
		request.setTitle("Aviso corregido");
		when(adRepository.existsBySlugAndIdNot("aviso-corregido", 5L)).thenReturn(false);

		AdResponseDto corrected = service.update("owner@test.com", 5L, request);
		assertEquals("DRAFT", corrected.getStatus());
		assertNull(corrected.getModerationReason());

		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);
		AdResponseDto resent = service.publish("owner@test.com", 5L);
		assertEquals("ACTIVE", resent.getStatus());
	}

	@Test
	void duplicateOfActiveAdIsDraftWithoutZoneOrImagesStateInheritance() {
		Ad original = draftAd();
		original.setStatus(AdStatus.ACTIVE);
		original.setZoneSlug("el-poblado");
		when(adRepository.findById(5L)).thenReturn(Optional.of(original));
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.DRAFT)).thenReturn(0L);
		when(adRepository.existsBySlug(any())).thenReturn(false);

		AdResponseDto copy = service.duplicate("owner@test.com", 5L);

		assertEquals("DRAFT", copy.getStatus());
		assertNull(copy.getZoneSlug());
		assertEquals("Aviso (copia)", copy.getTitle());
		assertEquals(1, copy.getPhotoIds().size());
		assertNull(copy.getPublishedAt());
	}

	@Test
	void deletesOwnedAdAndRejectsForeignAd() {
		Ad ad = draftAd();
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));

		service.delete("owner@test.com", 5L);

		verify(adRepository).delete(ad);

		Ad foreignAd = draftAd();
		foreignAd.setId(6L);
		Account otherAccount = new Account();
		otherAccount.setIdAccount(99L);
		profile.setAccount(otherAccount);
		when(adRepository.findById(6L)).thenReturn(Optional.of(foreignAd));

		assertThrows(com.webapplication.ss_app.exception.ResourceNotFoundException.class,
				() -> service.delete("owner@test.com", 6L));
		verify(adRepository, never()).delete(foreignAd);
	}

	@Test
	void pausingAccountPausesAllActiveAds() {
		Ad ad1 = draftAd();
		ad1.setStatus(AdStatus.ACTIVE);
		Ad ad2 = draftAd();
		ad2.setId(6L);
		ad2.setStatus(AdStatus.ACTIVE);
		when(adRepository.findByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE))
				.thenReturn(List.of(ad1, ad2));

		int paused = service.pauseAllForAccount(10L);

		assertEquals(2, paused);
		assertEquals(AdStatus.PAUSED, ad1.getStatus());
		assertEquals(AdStatus.PAUSED, ad2.getStatus());
	}

	@Test
	void pausingProfilePausesOnlyItsActiveAds() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.ACTIVE);
		when(adRepository.findByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(List.of(ad));

		int paused = service.pauseAllForProfile(2L);

		assertEquals(1, paused);
		assertEquals(AdStatus.PAUSED, ad.getStatus());
	}

	@Test
	void updatingWithSamePhotoIdsReusesExistingAdPhotoRowAndDeduplicates() {
		Ad ad = draftAd();
		AdPhoto originalLink = ad.getPhotos().get(0);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		AdRequest request = new AdRequest();
		request.setPhotoIds(List.of(1L, 1L));

		service.update("owner@test.com", 5L, request);

		assertEquals(1, ad.getPhotos().size());
		assertSame(originalLink, ad.getPhotos().get(0));
		assertEquals(0, ad.getPhotos().get(0).getSortOrder());
	}

	@Test
	void updatingPhotosKeepsExistingRowsAndOnlyAddsNewOnes() {
		Ad ad = draftAd();
		AdPhoto originalLink = ad.getPhotos().get(0);
		ProfilePhoto secondApproved = photo(3L, ModerationStatus.APPROVED);
		profile.setPhotos(new ArrayList<>(List.of(approvedPhoto, pendingPhoto, secondApproved)));
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		AdRequest request = new AdRequest();
		request.setPhotoIds(List.of(3L, 1L));

		service.update("owner@test.com", 5L, request);

		assertEquals(2, ad.getPhotos().size());
		assertSame(originalLink, ad.getPhotos().stream()
				.filter(ap -> ap.getPhoto().getId().equals(1L)).findFirst().orElseThrow());
		assertEquals(1, ad.getPhotos().stream()
				.filter(ap -> ap.getPhoto().getId().equals(1L)).findFirst().orElseThrow().getSortOrder());
		assertEquals(0, ad.getPhotos().stream()
				.filter(ap -> ap.getPhoto().getId().equals(3L)).findFirst().orElseThrow().getSortOrder());

		// Quitar una foto: la restante se conserva y la eliminada sale de la colección.
		AdRequest removeRequest = new AdRequest();
		removeRequest.setPhotoIds(List.of(1L));
		service.update("owner@test.com", 5L, removeRequest);
		assertEquals(1, ad.getPhotos().size());
		assertSame(originalLink, ad.getPhotos().get(0));
	}

	@Test
	void createDraftCopiesPhysicalDefaultsAndProfileEditDoesNotOverwriteAd() {
		profile.setHairColor("Brown");
		profile.setHeightCm(170);
		profile.setWeightKg(58);
		profile.setOrientation(com.webapplication.ss_app.dtos.enums.Orientation.HETEROSEXUAL);
		AdRequest request = new AdRequest();
		request.setTitle("Nuevo anuncio");
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.DRAFT)).thenReturn(0L);

		AdResponseDto created = service.createDraft("owner@test.com", 2L, request);

		assertEquals("Brown", created.getHairColor());
		assertEquals(170, created.getHeightCm());
		assertEquals(58, created.getWeightKg());

		Ad ad = draftAd();
		ad.setHairColor("Brown");
		ad.setHeightCm(170);
		profile.setHairColor("Blonde");
		profile.setHeightCm(180);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));
		when(adRepository.save(ad)).thenReturn(ad);

		assertEquals("Brown", ad.getHairColor());
		AdResponseDto refreshed = service.refreshFromProfile("owner@test.com", 5L);
		assertEquals("Blonde", refreshed.getHairColor());
		assertEquals(180, refreshed.getHeightCm());
	}

	@Test
	void publishingFirstAdActivatesDraftProfile() {
		Ad ad = draftAd();
		profile.setStatus(ProfileStatus.DRAFT);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(1L);

		service.publish("owner@test.com", 5L);

		assertEquals(ProfileStatus.ACTIVE, profile.getStatus());
		verify(profileRepository).save(profile);
	}

	@Test
	void pausingLastActiveAdReturnsProfileToDraft() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.ACTIVE);
		profile.setStatus(ProfileStatus.ACTIVE);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(0L);

		service.pause("owner@test.com", 5L);

		assertEquals(AdStatus.PAUSED, ad.getStatus());
		assertEquals(ProfileStatus.DRAFT, profile.getStatus());
		verify(profileRepository).save(profile);
	}

	@Test
	void resumingPausedAdReactivatesProfile() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.PAUSED);
		profile.setStatus(ProfileStatus.DRAFT);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(1L);

		service.resume("owner@test.com", 5L);

		assertEquals(AdStatus.ACTIVE, ad.getStatus());
		assertEquals(ProfileStatus.ACTIVE, profile.getStatus());
		verify(profileRepository).save(profile);
	}

	@Test
	void deletingLastActiveAdReturnsProfileToDraft() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.ACTIVE);
		profile.setStatus(ProfileStatus.ACTIVE);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(0L);

		service.delete("owner@test.com", 5L);

		assertEquals(ProfileStatus.DRAFT, profile.getStatus());
		verify(profileRepository).save(profile);
	}

	@Test
	void approvingPendingAdActivatesDraftProfile() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.PENDING_REVIEW);
		profile.setStatus(ProfileStatus.DRAFT);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(subscriptionService.maxProfilesFor(account)).thenReturn(3);
		when(adRepository.countByProfile_Account_IdAccountAndStatus(10L, AdStatus.ACTIVE)).thenReturn(0L);
		when(adRepository.countActiveSameZoneForProfile(anyLong(), any(), any(), any(), anyLong())).thenReturn(0L);
		when(adRepository.countActiveSameCoverAndZoneForAccount(anyLong(), any(), anyLong(), any(), any(),
				anyLong())).thenReturn(0L);
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(1L);

		AdResponseDto response = service.approve(5L);

		assertEquals("ACTIVE", response.getStatus());
		assertEquals(ProfileStatus.ACTIVE, profile.getStatus());
	}

	@Test
	void rejectingPendingAdKeepsProfileDraft() {
		Ad ad = draftAd();
		ad.setStatus(AdStatus.PENDING_REVIEW);
		profile.setStatus(ProfileStatus.DRAFT);
		when(adRepository.findById(5L)).thenReturn(Optional.of(ad));
		when(adRepository.countByProfile_IdAndStatus(2L, AdStatus.ACTIVE)).thenReturn(0L);

		AdResponseDto response = service.reject(5L, "Fotos borrosas");

		assertEquals("REJECTED", response.getStatus());
		assertEquals("Fotos borrosas", response.getModerationReason());
		assertEquals(ProfileStatus.DRAFT, profile.getStatus());
		verify(profileRepository, never()).save(profile);
	}
}
