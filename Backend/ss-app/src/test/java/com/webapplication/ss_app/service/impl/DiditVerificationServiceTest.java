package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.DiditSessionResponse;
import com.webapplication.ss_app.dtos.response.VerificationSessionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.VerificationRequest;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationRequestRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DiditVerificationServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private VerificationRequestRepository requestRepository;

	@Mock
	private ModerationAuditService moderationAuditService;

	@Mock
	private DiditClient diditClient;

	@Mock
	private FunnelService funnelService;

	@Mock
	private AdService adService;

	@Mock
	private SiteConfigService siteConfigService;

	@Mock
	private DiditCreditService diditCreditService;

	private DiditVerificationService service;

	private User user;
	private Account account;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new DiditVerificationService(userRepository, profileRepository, requestRepository,
				moderationAuditService, diditClient, funnelService, adService, siteConfigService, diditCreditService);
		ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:4200");
		ReflectionTestUtils.setField(service, "defaultRequiredChecks",
				"ID_DOCUMENT,PASSIVE_LIVENESS,FACE_MATCH");
		ReflectionTestUtils.setField(service, "defaultDocumentMinAge", 18);
		when(siteConfigService.valueOr(eq("verification_required_checks"), anyString()))
				.thenReturn("ID_DOCUMENT,PASSIVE_LIVENESS,FACE_MATCH");
		when(siteConfigService.intValue(eq("minimum_age"), any(Integer.class))).thenReturn(18);

		account = new Account();
		account.setIdAccount(10L);
		account.setUserName("Ava");
		account.setType(AccountType.AGENCY);
		account.setStatus(AccountStatus.ACTIVE);

		user = new User();
		user.setEmail("ava@test.com");
		user.setAccount(account);

		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
		profile.setStatus(ProfileStatus.DRAFT);
		profile.setVerificationStatus(VerificationStatus.PENDING);
	}

	@Test
	void createsAPendingRequestAndReturnsTheHostedUrl() {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.APPROVED)).thenReturn(false);
		when(requestRepository.existsByAccount_IdAccountAndLevelAndStatus(10L, VerificationLevel.ACCOUNT,
				VerificationRequestStatus.PENDING)).thenReturn(false);
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(invocation -> {
			VerificationRequest request = invocation.getArgument(0);
			request.setId(5L);
			return request;
		});

		DiditSessionResponse session = new DiditSessionResponse();
		session.setSessionId("session-1");
		session.setUrl("https://verify.didit.me/session/abc");
		when(diditClient.createSession(anyString(), nullable(String.class))).thenReturn(session);

		VerificationSessionDto response = service.createSession("ava@test.com", null);

		assertEquals("https://verify.didit.me/session/abc", response.getUrl());
		assertEquals("session-1", response.getSessionId());
		verify(diditClient).createSession("verification-5", null);
		verify(moderationAuditService).record("ava@test.com", "VERIFICATION_SESSION_CREATED", "VERIFICATION", "5",
				"DIDIT session-1");
	}

	@Test
	void rejectsCreatingASessionForAnAlreadyVerifiedAccount() {
		account.setIdentity(new com.webapplication.ss_app.entity.VerifiedIdentity());
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));

		org.junit.jupiter.api.Assertions.assertThrows(
				com.webapplication.ss_app.exception.BusinessRuleException.class,
				() -> service.createSession("ava@test.com", null));
	}

	@Test
	void approvesAProfileWhenDiditSaysApproved() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-1")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-1")).thenReturn(fullDecision("Approved"));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);

		service.handleWebhook(payload("event-1", "session-1", "Approved"));

		assertEquals(VerificationRequestStatus.APPROVED, request.getStatus());
		assertEquals(VerificationStatus.VERIFIED, profile.getVerificationStatus());
		assertEquals("didit", request.getReviewedBy());
		assertNotNull(request.getProviderEventId());
		assertTrue(request.getProviderChecks().contains("ID_DOCUMENT=PASS"));
	}

	@Test
	void approvedWithoutFullChecksDoesNotGrantIdentity() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-incomplete")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-1"))
				.thenReturn(new DiditClient.Decision("Approved", true, false, true, 25));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.handleWebhook(payload("event-incomplete", "session-1", "Approved"));

		assertEquals(VerificationRequestStatus.REJECTED, request.getStatus());
		assertEquals(VerificationStatus.REJECTED, profile.getVerificationStatus());
		assertTrue(request.getRejectionReason().contains("Verificación incompleta"));
	}

	@Test
	void approvedWithoutDocumentAgeDoesNotGrantIdentity() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-noage")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-1"))
				.thenReturn(new DiditClient.Decision("Approved", true, true, true, 16));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.handleWebhook(payload("event-noage", "session-1", "Approved"));

		assertEquals(VerificationRequestStatus.REJECTED, request.getStatus());
		assertEquals(VerificationStatus.REJECTED, profile.getVerificationStatus());
		assertTrue(request.getRejectionReason().contains("mayoría de edad"));
	}

	@Test
	void approvedWebhookWithoutDecisionStaysPending() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-pending")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-1")).thenReturn(null);

		service.handleWebhook(payload("event-pending", "session-1", "Approved"));

		assertEquals(VerificationRequestStatus.PENDING, request.getStatus());
		assertEquals(VerificationStatus.PENDING, profile.getVerificationStatus());
		verify(requestRepository, never()).save(any());
	}

	@Test
	void rejectsAProfileWhenDiditSaysDeclined() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-2")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);

		service.handleWebhook(payload("event-2", "session-1", "Declined"));

		assertEquals(VerificationRequestStatus.REJECTED, request.getStatus());
		assertEquals(VerificationStatus.REJECTED, profile.getVerificationStatus());
		assertEquals("Verificación rechazada por el proveedor", request.getRejectionReason());
	}

	@Test
	void expiresTheRequestWhenTheUserAbandons() {
		VerificationRequest request = pendingProfileRequest();
		when(requestRepository.existsByProviderEventId("event-3")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-1")).thenReturn(Optional.of(request));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.handleWebhook(payload("event-3", "session-1", "Abandoned"));

		assertEquals(VerificationRequestStatus.EXPIRED, request.getStatus());
	}

	@Test
	void approvingAnIndependentAccountAlsoVerifiesItsProfile() {
		account.setType(AccountType.INDEPENDENT);
		profile.setVerificationStatus(VerificationStatus.PENDING);
		profile.setVerificationLevel(ProfileVerificationLevel.NONE);

		VerificationRequest request = new VerificationRequest();
		request.setId(6L);
		request.setAccount(account);
		request.setLevel(VerificationLevel.ACCOUNT);
		request.setStatus(VerificationRequestStatus.PENDING);
		request.setProvider("DIDIT");
		request.setProviderReference("session-acc");

		when(requestRepository.existsByProviderEventId("event-acc")).thenReturn(false);
		when(requestRepository.findByProviderReference("session-acc")).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-acc")).thenReturn(fullDecision("Approved"));
		when(profileRepository.findByAccountIdWithPhotos(10L)).thenReturn(List.of(profile));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);

		service.handleWebhook(payloadFor("event-acc", "session-acc", "Approved",
				"{\"event_id\":\"event-acc\",\"webhook_type\":\"status.updated\","
						+ "\"session_id\":\"session-acc\",\"status\":\"Approved\"}"));

		assertEquals(VerificationRequestStatus.APPROVED, request.getStatus());
		assertEquals(VerificationStatus.VERIFIED, profile.getVerificationStatus());
		assertEquals(ProfileVerificationLevel.IDENTITY_VERIFIED, profile.getVerificationLevel());
	}

	@Test
	void ignoresDuplicateEvents() {
		when(requestRepository.existsByProviderEventId("event-1")).thenReturn(true);
		when(requestRepository.findByProviderReference("session-1"))
				.thenReturn(Optional.of(pendingProfileRequest()));

		service.handleWebhook(payload("event-1", "session-1", "Approved"));

		verify(requestRepository, never()).save(any());
	}

	@Test
	void ignoresEventsThatAreNotStatusUpdates() {
		service.handleWebhook(payload("event-9", "session-1", "Approved", "data.updated"));

		verify(requestRepository, never()).findByProviderReference(anyString());
	}

	@Test
	void refreshAppliesTheProviderDecision() {
		VerificationRequest request = pendingProfileRequest();
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(requestRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(request));
		when(diditClient.fetchDecision("session-1")).thenReturn(fullDecision("Approved"));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);

		var response = service.refreshMyRequest("ava@test.com", 5L);

		assertEquals("APPROVED", response.getStatus());
		assertTrue(response.isAgeVerified());
		assertEquals(VerificationStatus.VERIFIED, profile.getVerificationStatus());
	}

	@Test
	void expiresStaleManualRequests() {
		ReflectionTestUtils.setField(service, "schedulerEnabled", true);
		ReflectionTestUtils.setField(service, "expiryHours", 24L);

		VerificationRequest request = pendingProfileRequest();
		request.setProvider("MANUAL");

		when(requestRepository.findByStatusAndSubmittedAtBefore(eq(VerificationRequestStatus.PENDING),
				any(Instant.class))).thenReturn(List.of(request));
		when(requestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.expireStaleRequests();

		assertEquals(VerificationRequestStatus.EXPIRED, request.getStatus());
		verify(moderationAuditService).record("system", "VERIFICATION_EXPIRED", "VERIFICATION", "5", null);
	}

	private DiditClient.Decision fullDecision(String status) {
		return new DiditClient.Decision(status, true, true, true, 25);
	}

	private VerificationRequest pendingProfileRequest() {
		VerificationRequest request = new VerificationRequest();
		request.setId(5L);
		request.setAccount(account);
		request.setProfile(profile);
		request.setLevel(VerificationLevel.PROFILE);
		request.setStatus(VerificationRequestStatus.PENDING);
		request.setProvider("DIDIT");
		request.setProviderReference("session-1");
		return request;
	}

	private byte[] payloadFor(String eventId, String sessionId, String status, String json) {
		return json.getBytes(StandardCharsets.UTF_8);
	}

	private byte[] payload(String eventId, String sessionId, String status, String type) {
		String json = "{\"event_id\":\"" + eventId + "\",\"webhook_type\":\"" + type + "\","
				+ "\"session_id\":\"" + sessionId + "\",\"status\":\"" + status + "\","
				+ "\"vendor_data\":\"verification-5\",\"created_at\":1700000000}";
		return json.getBytes(StandardCharsets.UTF_8);
	}

	private byte[] payload(String eventId, String sessionId, String status) {
		return payload(eventId, sessionId, status, "status.updated");
	}
}
