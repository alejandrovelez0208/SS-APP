package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.AdminProfileDetailDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePageDto;
import com.webapplication.ss_app.dtos.response.AdminProfileStatusAuditDto;
import com.webapplication.ss_app.dtos.response.AdminProfileSummaryDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileStatusAudit;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository.ProfileCollectionCounts;
import com.webapplication.ss_app.repositories.interfaz.ProfileStatusAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationAuditRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

@ExtendWith(MockitoExtension.class)
class AdminProfileServiceImplTest {

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private ProfileStatusAuditRepository statusAuditRepository;

	@Mock
	private ProfileVerificationAuditRepository verificationAuditRepository;

	@Mock
	private ModerationAuditService moderationAuditService;

	private AdminProfileServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AdminProfileServiceImpl(profileRepository, statusAuditRepository, verificationAuditRepository,
				moderationAuditService);
	}

	@Test
	void mapsProfileDetail() {
		Profile profile = buildProfile(ProfileStatus.ACTIVE);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.findServicesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findDeparturesByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findChannelsByProfileId(1L)).thenReturn(List.of());
		when(profileRepository.findModalitiesByProfileId(1L)).thenReturn(List.of());

		AdminProfileDetailDto detail = service.getById(1L);

		assertEquals(1L, detail.getId());
		assertEquals("Ava", detail.getProfileName());
		assertEquals("owner@test.com", detail.getAccountEmail());
		assertEquals("COP", detail.getCurrency());
	}

	@Test
	void pausesAnActiveProfileAndWritesAudit() {
		Profile profile = buildProfile(ProfileStatus.ACTIVE);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.countServicesAndChannels(List.of(1L))).thenReturn(List.of(counts(1L, 1, 1)));

		AdminProfileSummaryDto summary = service.updateStatus(1L, ProfileStatus.PAUSED, "requested", "admin@test.com");

		assertEquals(ProfileStatus.PAUSED, summary.getStatus());

		ArgumentCaptor<ProfileStatusAudit> captor = ArgumentCaptor.forClass(ProfileStatusAudit.class);
		verify(statusAuditRepository).save(captor.capture());
		ProfileStatusAudit audit = captor.getValue();
		assertEquals(ProfileStatus.ACTIVE, audit.getPreviousStatus());
		assertEquals(ProfileStatus.PAUSED, audit.getNewStatus());
		assertEquals("admin@test.com", audit.getChangedBy());
		assertEquals("requested", audit.getReason());
	}

	@Test
	void doesNotWriteAuditWhenStatusDoesNotChange() {
		Profile profile = buildProfile(ProfileStatus.ACTIVE);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.countServicesAndChannels(List.of(1L))).thenReturn(List.of(counts(1L, 1, 1)));

		service.updateStatus(1L, ProfileStatus.ACTIVE, null, "admin@test.com");

		verify(statusAuditRepository, never()).save(any());
	}

	@Test
	void rejectsPausingADraftProfile() {
		Profile profile = buildProfile(ProfileStatus.DRAFT);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));

		assertThrows(BusinessRuleException.class,
				() -> service.updateStatus(1L, ProfileStatus.PAUSED, null, "admin@test.com"));
	}

	@Test
	void rejectsUnknownProfile() {
		when(profileRepository.findByIdWithAccountAndPhotos(99L)).thenReturn(Optional.empty());

		assertThrows(com.webapplication.ss_app.exception.ResourceNotFoundException.class,
				() -> service.getById(99L));
	}

	@Test
	void verifiesAProfileAndWritesHistory() {
		Profile profile = buildProfile(ProfileStatus.DRAFT);
		profile.setVerificationStatus(VerificationStatus.PENDING);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.countServicesAndChannels(List.of(1L))).thenReturn(List.of(counts(1L, 1, 1)));

		service.updateVerification(1L, VerificationStatus.VERIFIED, "documents ok", "admin@test.com");

		assertEquals(VerificationStatus.VERIFIED, profile.getVerificationStatus());
		verify(verificationAuditRepository).save(any(com.webapplication.ss_app.entity.ProfileVerificationAudit.class));
	}

	@Test
	void rejectingAVerificationHidesAnActiveProfile() {
		Profile profile = buildProfile(ProfileStatus.ACTIVE);
		profile.setVerificationStatus(VerificationStatus.PENDING);
		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(profileRepository.countServicesAndChannels(List.of(1L))).thenReturn(List.of(counts(1L, 1, 1)));

		service.updateVerification(1L, VerificationStatus.REJECTED, "invalid documents", "admin@test.com");

		assertEquals(VerificationStatus.REJECTED, profile.getVerificationStatus());
		assertEquals(ProfileStatus.INACTIVE, profile.getStatus());
	}

	@Test
	void mapsStatusHistory() {		when(profileRepository.existsById(1L)).thenReturn(true);
		when(statusAuditRepository.findByProfile_IdOrderByChangedAtDesc(1L)).thenReturn(List.of(
				ProfileStatusAudit.builder().id(7L).changedBy("admin@test.com")
						.previousStatus(ProfileStatus.ACTIVE).newStatus(ProfileStatus.PAUSED)
						.reason("test").changedAt(Instant.parse("2026-01-01T00:00:00Z")).build()));

		List<AdminProfileStatusAuditDto> history = service.getStatusHistory(1L);

		assertEquals(1, history.size());
		assertEquals("admin@test.com", history.get(0).getChangedBy());
		assertEquals(ProfileStatus.PAUSED, history.get(0).getNewStatus());
	}

	@Test
	void returnsEmptyPageWithZeroOverview() {
		when(profileRepository.findAdminProfileIds(any(), any(), any(), any(), any()))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));
		when(profileRepository.countProfilesByStatus()).thenReturn(List.of());

		AdminProfilePageDto page = service.getProfilesPage(null, null, null, null, 0, 10);

		assertNotNull(page);
		assertEquals(0, page.getTotalElements());
		assertEquals(0, page.getOverview().getTotal());
	}

	private Profile buildProfile(ProfileStatus status) {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setUserName("Agency");
		account.setType(AccountType.AGENCY);
		account.setStatus(AccountStatus.ACTIVE);

		User owner = new User();
		owner.setEmail("owner@test.com");
		owner.setEnabled(true);
		account.setOwner(owner);

		Profile profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
		profile.setGender(Gender.FEMALE);
		profile.setAge(27);
		profile.setCity("Medellín");
		profile.setCountry("Colombia");
		profile.setCurrency("COP");
		profile.setBasicRate(BigDecimal.valueOf(250000));
		profile.setStatus(status);
		profile.setVerificationStatus(VerificationStatus.VERIFIED);
		profile.setCompletedAt(status == ProfileStatus.DRAFT ? null : Instant.parse("2026-01-01T00:00:00Z"));
		profile.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
		profile.setUpdatedAt(Instant.parse("2026-01-02T00:00:00Z"));
		return profile;
	}

	private ProfileCollectionCounts counts(Long id, long services, long channels) {
		return new ProfileCollectionCounts() {
			@Override
			public Long getProfileId() {
				return id;
			}

			@Override
			public long getServicesCount() {
				return services;
			}

			@Override
			public long getChannelsCount() {
				return channels;
			}
		};
	}
}
