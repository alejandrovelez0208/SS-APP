package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.MemberPreferenceType;
import com.webapplication.ss_app.dtos.enums.Role;
import com.webapplication.ss_app.dtos.request.UserRequest;
import com.webapplication.ss_app.dtos.response.LoginResponse;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.EmailNotVerifiedException;
import com.webapplication.ss_app.exception.InvalidTokenException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.MemberPreferenceRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileStatusAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.RefreshTokenRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.security.JwtUtil;
import com.webapplication.ss_app.security.LoginAttemptService;
import com.webapplication.ss_app.service.interfaz.EmailService;
import com.webapplication.ss_app.util.ServiceUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private AccountRepository accountRepository;

	@Mock
	private MemberPreferenceRepository memberPreferenceRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private RefreshTokenService refreshTokenService;

	@Mock
	private EmailService emailService;

	@Mock
	private RefreshTokenRepository refreshTokenRepository;

	@Mock
	private ProfileStatusAuditRepository profileStatusAuditRepository;

	@Mock
	private ProfileVerificationAuditRepository profileVerificationAuditRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtUtil jwtUtil;

	@Mock
	private ServiceUtils serviceUtils;

	@Mock
	private LoginAttemptService loginAttemptService;

	@Mock
	private FunnelService funnelService;

	@Mock
	private LegalDocumentService legalDocumentService;

	@InjectMocks
	private AuthServiceImpl service;

	@BeforeEach
	void setUp() {
		when(jwtUtil.generateToken(anyString(), anyString())).thenReturn("access-token");
		when(refreshTokenService.createToken(any(User.class))).thenReturn("refresh-token");
		when(legalDocumentService.getActive("terms")).thenReturn(
				com.webapplication.ss_app.dtos.response.LegalDocumentDto.builder().slug("terms").version("2026-12-28").build());
		when(legalDocumentService.getActive("privacy")).thenReturn(
				com.webapplication.ss_app.dtos.response.LegalDocumentDto.builder().slug("privacy").version("2026-12-28").build());
	}

	@Test
	void signupSavesAccountAndSendsVerificationEmail() {
		UserRequest request = new UserRequest();
		request.setEmail("new@test.com");
		request.setPassword("secret123");
		request.setUserName("New User");
		request.setAccountType(AccountType.INDEPENDENT);
		request.setTermsAccepted(true);

		when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("encoded");
		when(accountRepository.save(any(Account.class))).thenAnswer((invocation) -> invocation.getArgument(0));
		when(profileRepository.save(any(Profile.class))).thenAnswer((invocation) -> invocation.getArgument(0));

		LoginResponse response = service.signup(request);

		assertEquals("new@test.com", response.getEmail());
		assertEquals("New User", response.getFullName());
		assertEquals("access-token", response.getToken());
		assertEquals("refresh-token", response.getRefreshToken());
		org.mockito.ArgumentCaptor<Account> accountCaptor = org.mockito.ArgumentCaptor.forClass(Account.class);
		verify(accountRepository).save(accountCaptor.capture());
		assertEquals("2026-12-28", accountCaptor.getValue().getTermsAcceptedVersion());
		assertEquals("2026-12-28", accountCaptor.getValue().getPrivacyAcceptedVersion());
		assertTrue(accountCaptor.getValue().getTermsAcceptedAt() != null);
		verify(emailService).sendVerificationEmail(org.mockito.ArgumentMatchers.eq("new@test.com"), anyString());
	}

	@Test
	void signupRejectsWithoutTermsAcceptance() {
		UserRequest request = new UserRequest();
		request.setEmail("noterms@test.com");
		request.setPassword("secret123");
		request.setUserName("No Terms");
		request.setAccountType(AccountType.INDEPENDENT);
		request.setTermsAccepted(false);

		assertThrows(com.webapplication.ss_app.exception.BusinessRuleException.class,
				() -> service.signup(request));

		verify(accountRepository, never()).save(any(Account.class));
	}

	@Test
	void signupCreatesAMemberPreferenceWithoutAProfile() {
		UserRequest request = new UserRequest();
		request.setEmail("member@test.com");
		request.setPassword("secret123");
		request.setUserName("Member");
		request.setAccountType(AccountType.MEMBER);
		request.setTermsAccepted(true);
		request.setIdentity(Gender.MALE);
		request.setPreference(MemberPreferenceType.WOMAN);

		when(userRepository.existsByEmail("member@test.com")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("encoded");
		when(accountRepository.save(any(Account.class))).thenAnswer((invocation) -> invocation.getArgument(0));

		LoginResponse response = service.signup(request);

		assertEquals(AccountType.MEMBER, response.getAccountType());
		assertNull(response.getProfileId());
		assertTrue(response.isProfileComplete());
		verify(memberPreferenceRepository).save(any(com.webapplication.ss_app.entity.MemberPreference.class));
		verify(profileRepository, never()).save(any(Profile.class));
	}

	@Test
	void loginRejectsUsersWithUnverifiedEmail() {
		User user = buildUser(false);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("secret123", "hash")).thenReturn(true);

		assertThrows(EmailNotVerifiedException.class, () -> service.login("ava@test.com", "secret123"));
		verify(refreshTokenService, never()).createToken(any());
	}

	@Test
	void loginReturnsTokensForVerifiedUsers() {
		User user = buildUser(true);
		Profile profile = buildProfile();
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("secret123", "hash")).thenReturn(true);
		when(profileRepository.findFirstByAccount_IdAccountOrderByIdAsc(10L)).thenReturn(Optional.of(profile));

		LoginResponse response = service.login("ava@test.com", "secret123");

		assertEquals("access-token", response.getToken());
		assertTrue(response.isEmailVerified());
		assertEquals(2L, response.getProfileId());
		assertEquals(10L, response.getAccountId());
	}

	@Test
	void currentUserUsesTheOrderedPrimaryProfileForCompleteness() {
		User user = buildUser(true);
		Profile profile = buildProfile();
		profile.setCompletedAt(Instant.now());
		when(serviceUtils.getUserByEmailOrThrow("ava@test.com")).thenReturn(user);
		when(profileRepository.findFirstByAccount_IdAccountOrderByIdAsc(10L))
				.thenReturn(Optional.of(profile));

		LoginResponse response = service.currentUser("ava@test.com");

		assertEquals(2L, response.getProfileId());
		assertEquals(10L, response.getAccountId());
		assertTrue(response.isProfileComplete());
	}

	@Test
	void verifyEmailActivatesACompletedProfile() {
		User user = buildUser(false);
		user.setVerificationToken("token");
		user.setVerificationTokenExpiry(Instant.now().plusSeconds(60));
		Profile profile = buildProfile();
		profile.setCompletedAt(Instant.now());
		profile.setVerificationLevel(com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel.AGE_VERIFIED);

		when(userRepository.findByVerificationToken("token")).thenReturn(Optional.of(user));
		when(profileRepository.findFirstByAccount_IdAccountOrderByIdAsc(10L)).thenReturn(Optional.of(profile));

		service.verifyEmail("token");

		assertTrue(user.isEmailVerified());
		assertNull(user.getVerificationToken());
		assertEquals(com.webapplication.ss_app.dtos.enums.ProfileStatus.ACTIVE, profile.getStatus());
		verify(userRepository).save(user);
		verify(profileRepository).save(profile);
	}

	@Test
	void verifyEmailRejectsExpiredTokens() {
		User user = buildUser(false);
		user.setVerificationTokenExpiry(Instant.now().minusSeconds(60));
		when(userRepository.findByVerificationToken("expired")).thenReturn(Optional.of(user));

		assertThrows(InvalidTokenException.class, () -> service.verifyEmail("expired"));
	}

	@Test
	void resendVerificationRotatesTheTokenAndSendsAnEmail() {
		User user = buildUser(false);
		when(serviceUtils.getUserByEmailOrThrow("ava@test.com")).thenReturn(user);

		service.resendVerificationEmail("ava@test.com");

		verify(userRepository).save(user);
		verify(emailService).sendVerificationEmail(org.mockito.ArgumentMatchers.eq("ava@test.com"), anyString());
	}

	@Test
	void deletionRemovesTokensAndTheAccount() {
		User user = buildUser(true);
		when(serviceUtils.getUserByEmailOrThrow("ava@test.com")).thenReturn(user);

		service.deleteAccount("ava@test.com");

		verify(refreshTokenRepository).deleteByUser(user);
		verify(accountRepository).delete(user.getAccount());
	}

	@Test
	void resetPasswordUpdatesTheStoredPassword() {
		User user = buildUser(true);
		user.setPasswordResetToken("reset");
		user.setPasswordResetTokenExpiry(Instant.now().plusSeconds(60));
		when(userRepository.findByPasswordResetToken("reset")).thenReturn(Optional.of(user));
		when(passwordEncoder.encode("newSecret1")).thenReturn("new-hash");

		service.resetPassword("reset", "newSecret1");

		assertEquals("new-hash", user.getPassword());
		assertNull(user.getPasswordResetToken());
		verify(userRepository).save(user);
	}

	@Test
	void resetPasswordRejectsExpiredTokens() {
		User user = buildUser(true);
		user.setPasswordResetTokenExpiry(Instant.now().minusSeconds(60));
		when(userRepository.findByPasswordResetToken("reset")).thenReturn(Optional.of(user));

		assertThrows(InvalidTokenException.class, () -> service.resetPassword("reset", "newSecret1"));
	}

	private User buildUser(boolean emailVerified) {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setUserName("Ava");
		account.setType(AccountType.INDEPENDENT);
		account.setStatus(AccountStatus.ACTIVE);

		User user = new User();
		user.setIdUsers(1L);
		user.setEmail("ava@test.com");
		user.setPassword("hash");
		user.setEnabled(true);
		user.setEmailVerified(emailVerified);
		user.setRole(Role.USER);
		user.setAccount(account);
		return user;
	}

	private Profile buildProfile() {
		Profile profile = new Profile();
		profile.setId(2L);
		profile.setProfileName("Ava");
		profile.setStatus(com.webapplication.ss_app.dtos.enums.ProfileStatus.DRAFT);
		return profile;
	}
}
