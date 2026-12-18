package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ConsentStatus;
import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileConsent;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.VerificationRequest;
import com.webapplication.ss_app.entity.VerifiedIdentity;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileConsentRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationAppealRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationRequestRepository;
import com.webapplication.ss_app.repositories.interfaz.VerifiedIdentityRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IdentityVerificationServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private AccountRepository accountRepository;

	@Mock
	private VerifiedIdentityRepository identityRepository;

	@Mock
	private VerificationRequestRepository requestRepository;

	@Mock
	private ProfileConsentRepository consentRepository;

	@Mock
	private VerificationDocumentStorage storage;

	@Mock
	private ModerationAuditService moderationAuditService;

	@Mock
	private VerificationAppealRepository appealRepository;

	@Mock
	private FunnelService funnelService;

	@Mock
	private AdService adService;

	@Mock
	private SiteConfigService siteConfigService;

	private IdentityVerificationServiceImpl service;

	private User user;
	private Account account;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new IdentityVerificationServiceImpl(userRepository, profileRepository, accountRepository,
				identityRepository, requestRepository, consentRepository, storage, moderationAuditService,
				new VerificationRoutingService(), appealRepository, funnelService, adService, siteConfigService);
		when(siteConfigService.valueOr(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(1));
		org.springframework.test.util.ReflectionTestUtils.setField(service, "documentsEnabled", true);

		account = new Account();
		account.setIdAccount(10L);
		account.setUserName("Ava");
		account.setType(AccountType.AGENCY);
		account.setStatus(AccountStatus.ACTIVE);

		user = new User();
		user.setEmail("ava@test.com");
		user.setEmailVerified(true);
		user.setAccount(account);

		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
		profile.setVerificationStatus(VerificationStatus.PENDING);
	}

	@Test
	void rejectsUnderageSubmissions() throws IOException {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));

		BusinessRuleException exception = assertThrows(BusinessRuleException.class,
				() -> service.submitAccountVerification("ava@test.com", IdentityDocumentType.CEDULA_CIUDADANIA,
						LocalDate.now().minusYears(17), image(), null, image()));

		assertEquals("You must be at least 18 years old to publish on this platform", exception.getMessage());
		verify(requestRepository, never()).save(any());
	}

	@Test
	void storesTheAccountRequestWithoutKeepingTheDocumentNumber() throws IOException {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.APPROVED)).thenReturn(false);
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.PENDING)).thenReturn(false);
		when(storage.store(any(MultipartFile.class), anyString())).thenReturn("verification/key");
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(invocation -> {
			VerificationRequest request = invocation.getArgument(0);
			request.setId(7L);
			return request;
		});

		VerificationDto response = service.submitAccountVerification("ava@test.com",
				IdentityDocumentType.CEDULA_CIUDADANIA, LocalDate.now().minusYears(25), image(), null, image());

		assertEquals(7L, response.getId());
		assertEquals("PENDING", response.getStatus());
		assertEquals("ACCOUNT", response.getLevel());
		assertEquals(2, response.getDocuments().size());

		ArgumentCaptor<VerificationRequest> captor = ArgumentCaptor.forClass(VerificationRequest.class);
		verify(requestRepository).save(captor.capture());
		assertEquals(64, captor.getValue().getDocumentHash().length());
		assertNotNull(captor.getValue().getBirthDate());
	}

	@Test
	void refusesASecondPendingAccountRequest() throws IOException {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.APPROVED)).thenReturn(false);
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.PENDING)).thenReturn(true);

		assertThrows(BusinessRuleException.class, () -> service.submitAccountVerification("ava@test.com",
				IdentityDocumentType.PASAPORTE, LocalDate.now().minusYears(30), image(), null, image()));
	}

	@Test
	void submitsAnAppealForARejectedRequest() {
		VerificationRequest request = pendingRequest(VerificationLevel.ACCOUNT, LocalDate.now().minusYears(30));
		request.setStatus(VerificationRequestStatus.REJECTED);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));
		when(appealRepository.existsByRequestIdAndStatus(5L, "PENDING")).thenReturn(false);
		when(appealRepository.save(any(com.webapplication.ss_app.entity.VerificationAppeal.class)))
				.thenAnswer(invocation -> {
					com.webapplication.ss_app.entity.VerificationAppeal appeal = invocation.getArgument(0);
					appeal.setId(11L);
					return appeal;
				});

		var appeal = service.submitAppeal("ava@test.com", 5L, "La selfie no se veía bien");

		assertEquals(11L, appeal.getId());
		assertEquals(5L, appeal.getRequestId());
		assertEquals("PENDING", appeal.getStatus());
		verify(moderationAuditService).record("ava@test.com", "VERIFICATION_APPEAL_SUBMITTED", "VERIFICATION", "5",
				"La selfie no se veía bien");
	}

	@Test
	void approvingAnAccountLinksTheVerifiedIdentity() {
		VerificationRequest request = pendingRequest(VerificationLevel.ACCOUNT, LocalDate.now().minusYears(30));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));

		VerifiedIdentity identity = new VerifiedIdentity();
		identity.setId(99L);
		when(identityRepository.findByDocumentHash("hash")).thenReturn(Optional.empty());
		when(identityRepository.save(any(VerifiedIdentity.class))).thenReturn(identity);
		when(accountRepository.existsByIdentity_Id(99L)).thenReturn(false);
		when(accountRepository.save(any(Account.class))).thenReturn(account);
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		VerificationDto response = service.decide(5L, VerificationRequestStatus.APPROVED, null, "admin@test.com");

		assertEquals("APPROVED", response.getStatus());
		assertSame(identity, account.getIdentity());
		assertEquals("admin@test.com", request.getReviewedBy());
	}

	@Test
	void approvingAProfileLinksOwnerAndConsent() {
		VerificationRequest request = pendingRequest(VerificationLevel.PROFILE, LocalDate.now().minusYears(22));

		VerifiedIdentity identity = new VerifiedIdentity();
		identity.setId(77L);
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));
		when(identityRepository.findByDocumentHash("hash")).thenReturn(Optional.empty());
		when(identityRepository.save(any(VerifiedIdentity.class))).thenReturn(identity);
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);
		when(consentRepository.findFirstByProfile_IdOrderByCreatedAtDesc(2L)).thenReturn(Optional.empty());
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.decide(5L, VerificationRequestStatus.APPROVED, null, "mod@test.com");

		assertEquals(VerificationStatus.VERIFIED, profile.getVerificationStatus());
		assertSame(identity, profile.getOwnerIdentity());
		verify(consentRepository).save(any(ProfileConsent.class));
	}

	@Test
	void rejectingAProfileMarksItRejected() {
		VerificationRequest request = pendingRequest(VerificationLevel.PROFILE, LocalDate.now().minusYears(22));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.decide(5L, VerificationRequestStatus.REJECTED, "  Blurry document  ", "mod@test.com");

		assertEquals(VerificationStatus.REJECTED, profile.getVerificationStatus());
		assertEquals("Blurry document", request.getRejectionReason());
	}

	@Test
	void submittingAProfileRecordsConsent() throws IOException {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));
		when(requestRepository.existsByProfile_IdAndLevelAndStatus(2L, VerificationLevel.PROFILE,
				VerificationRequestStatus.PENDING)).thenReturn(false);
		when(storage.store(any(MultipartFile.class), anyString())).thenReturn("verification/key");
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(invocation -> {
			VerificationRequest saved = invocation.getArgument(0);
			saved.setId(8L);
			return saved;
		});

		service.submitProfileVerification("ava@test.com", 2L, "v1", IdentityDocumentType.CEDULA_CIUDADANIA,
				LocalDate.now().minusYears(24), image(), null, image());

		ArgumentCaptor<ProfileConsent> captor = ArgumentCaptor.forClass(ProfileConsent.class);
		verify(consentRepository).save(captor.capture());
		assertEquals(ConsentStatus.ACCEPTED, captor.getValue().getStatus());
		assertEquals("v1", captor.getValue().getConsentVersion());
		assertNotNull(captor.getValue().getAcceptedAt());
		verify(moderationAuditService).record(anyString(), anyString(), anyString(), anyString(), anyString());
	}

	@Test
	void revokingConsentHidesAndUnverifiesTheProfile() {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));

		profile.setStatus(ProfileStatus.ACTIVE);
		ProfileConsent consent = new ProfileConsent();
		consent.setProfile(profile);
		consent.setStatus(ConsentStatus.ACCEPTED);
		consent.setConsentVersion("v1");

		when(consentRepository.findFirstByProfile_IdOrderByCreatedAtDesc(2L)).thenReturn(Optional.of(consent));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);

		service.revokeConsent("ava@test.com", 2L);

		assertEquals(ConsentStatus.REVOKED, consent.getStatus());
		assertNotNull(consent.getRevokedAt());
		assertEquals(VerificationStatus.PENDING, profile.getVerificationStatus());
		assertEquals(ProfileStatus.PAUSED, profile.getStatus());
		verify(moderationAuditService).record("ava@test.com", "CONSENT_REVOKED", "PROFILE", "2", null);
	}

	@Test
	void escalatingARequestKeepsItPendingAndAuditsTheAction() {
		VerificationRequest request = pendingRequest(VerificationLevel.ACCOUNT, LocalDate.now().minusYears(30));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		VerificationDto response = service.escalate(5L, "  Needs a senior review  ", "mod@test.com");

		assertEquals(true, response.isEscalated());
		assertEquals(VerificationRequestStatus.PENDING, request.getStatus());
		assertEquals("Needs a senior review", request.getEscalationReason());
		verify(moderationAuditService).record("mod@test.com", "VERIFICATION_ESCALATED", "VERIFICATION", "5",
				"Needs a senior review");
	}

	@Test
	void cannotDownloadADocumentFromAnotherRequest() {
		VerificationRequest request = pendingRequest(VerificationLevel.ACCOUNT, LocalDate.now().minusYears(30));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));

		assertThrows(RuntimeException.class, () -> service.downloadDocument(5L, 404L));
		verify(storage, never()).read(anyString());
	}

	@Test
	void rejectsUnsupportedDecisions() {
		assertThrows(BusinessRuleException.class,
				() -> service.decide(5L, VerificationRequestStatus.PENDING, null, "admin@test.com"));
		verify(requestRepository, never()).findByIdWithDetails(anyLong());
	}

	private VerificationRequest pendingRequest(VerificationLevel level, LocalDate birthDate) {
		VerificationRequest request = new VerificationRequest();
		request.setId(5L);
		request.setAccount(account);
		request.setProfile(level == VerificationLevel.PROFILE ? profile : null);
		request.setLevel(level);
		request.setStatus(VerificationRequestStatus.PENDING);
		request.setDocumentType(IdentityDocumentType.CEDULA_CIUDADANIA);
		request.setDocumentHash("hash");
		request.setBirthDate(birthDate);
		request.setSubmittedAt(java.time.Instant.now());
		return request;
	}

	private MultipartFile image() throws IOException {
		BufferedImage bufferedImage = new BufferedImage(220, 220, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(bufferedImage, "jpg", output);
		return new MockMultipartFile("file", "document.jpg", "image/jpeg", output.toByteArray());
	}
}
