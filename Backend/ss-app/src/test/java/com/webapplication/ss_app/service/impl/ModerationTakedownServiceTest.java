package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.ModerationTakedown;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ModerationTakedownRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserNotificationRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

@ExtendWith(MockitoExtension.class)
class ModerationTakedownServiceTest {

	@Mock
	private ModerationTakedownRepository takedownRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdRepository adRepository;
	@Mock
	private UserNotificationRepository notificationRepository;
	@Mock
	private ModerationAuditService moderationAuditService;

	private ModerationTakedownService service;

	@BeforeEach
	void setUp() {
		service = new ModerationTakedownService(takedownRepository, profileRepository, adRepository,
				notificationRepository, moderationAuditService);
	}

	@Test
	void hidingProfileSnapshotsActiveAdsAndPausesThem() {
		Profile profile = new Profile();
		profile.setId(10L);
		profile.setProfileName("QA");
		profile.setStatus(ProfileStatus.ACTIVE);
		Ad ad = new Ad();
		ad.setId(3L);
		ad.setProfile(profile);
		ad.setStatus(AdStatus.ACTIVE);
		ad.setTitle("Anuncio QA");
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(10L)).thenReturn(List.of(ad));
		when(adRepository.findByProfile_IdAndStatus(10L, AdStatus.ACTIVE)).thenReturn(List.of(ad));
		when(takedownRepository.save(any(ModerationTakedown.class))).thenAnswer(invocation -> {
			ModerationTakedown saved = invocation.getArgument(0);
			saved.setId(5L);
			return saved;
		});
		ArgumentCaptor<ModerationTakedown> captor = ArgumentCaptor.forClass(ModerationTakedown.class);

		service.recordProfileTakedown(profile, "nota", "motivo", "admin@test.com");

		assertEquals(AdStatus.PAUSED, ad.getStatus());
		verify(adRepository).saveAll(any());
		verify(takedownRepository).save(captor.capture());
		assertNotNull(captor.getValue().getSnapshotJson());
		org.junit.jupiter.api.Assertions.assertTrue(captor.getValue().getSnapshotJson().contains("\"status\":\"ACTIVE\""));
		verify(moderationAuditService).record(eq("admin@test.com"), eq("PROFILE_TAKEDOWN"), eq("PROFILE"), eq("10"),
				eq("takedown=5"));
	}

	@Test
	void restoringProfileRestoresPreviouslyActiveAds() {
		ModerationTakedown takedown = new ModerationTakedown();
		takedown.setId(5L);
		takedown.setEntityType("PROFILE");
		takedown.setEntityId(10L);
		takedown.setPreviousStatus("ACTIVE");
		takedown.setSnapshotJson(
				"{\"profileId\":10,\"status\":\"ACTIVE\",\"ads\":[{\"id\":3,\"status\":\"ACTIVE\"},{\"id\":4,\"status\":\"PAUSED\"}]}");
		Profile profile = new Profile();
		profile.setId(10L);
		profile.setStatus(ProfileStatus.INACTIVE);
		Ad previouslyActive = new Ad();
		previouslyActive.setId(3L);
		previouslyActive.setProfile(profile);
		previouslyActive.setStatus(AdStatus.PAUSED);
		Ad previouslyPaused = new Ad();
		previouslyPaused.setId(4L);
		previouslyPaused.setProfile(profile);
		previouslyPaused.setStatus(AdStatus.PAUSED);
		when(takedownRepository.findById(5L)).thenReturn(Optional.of(takedown));
		when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
		when(adRepository.findById(3L)).thenReturn(Optional.of(previouslyActive));

		service.restore(5L, "admin@test.com");

		assertEquals(AdStatus.ACTIVE, previouslyActive.getStatus());
		assertEquals(AdStatus.PAUSED, previouslyPaused.getStatus());
		assertEquals(ProfileStatus.ACTIVE, profile.getStatus());
		assertNotNull(takedown.getRestoredAt());
		verify(adRepository).save(previouslyActive);
		verify(moderationAuditService).record(eq("admin@test.com"), eq("TAKEDOWN_RESTORED"), eq("PROFILE"), eq("10"),
				eq("takedown=5"));
	}
}
