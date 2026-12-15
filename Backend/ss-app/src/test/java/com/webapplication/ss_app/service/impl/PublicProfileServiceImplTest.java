package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
		return photo;
	}
}
