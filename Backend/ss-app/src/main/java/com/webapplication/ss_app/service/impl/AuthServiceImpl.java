package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.Role;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.request.UserRequest;
import com.webapplication.ss_app.dtos.response.EmailValidationResponse;
import com.webapplication.ss_app.dtos.response.LoginResponse;
import com.webapplication.ss_app.dtos.response.MessageResponse;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.MemberPreference;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.AccountDeactivatedException;
import com.webapplication.ss_app.exception.BadCredentialsException;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.EmailAlreadyExistsException;
import com.webapplication.ss_app.exception.EmailNotVerifiedException;
import com.webapplication.ss_app.exception.InvalidCredentialsException;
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
import com.webapplication.ss_app.security.PasswordPolicy;
import com.webapplication.ss_app.service.interfaz.AuthService;
import com.webapplication.ss_app.service.interfaz.EmailService;
import com.webapplication.ss_app.util.ServiceUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final UserRepository userRepository;

	private final AccountRepository accountRepository;

	private final MemberPreferenceRepository memberPreferenceRepository;

	private final ProfileRepository profileRepository;

	private final RefreshTokenService refreshTokenService;

	private final EmailService emailService;

	private final RefreshTokenRepository refreshTokenRepository;

	private final ProfileStatusAuditRepository profileStatusAuditRepository;

	private final ProfileVerificationAuditRepository profileVerificationAuditRepository;

	private final PasswordEncoder passwordEncoder;

	private final JwtUtil jwtUtil;

	private final ServiceUtils serviceUtils;

	private final LoginAttemptService loginAttemptService;

	private final FunnelService funnelService;

	private final LegalDocumentService legalDocumentService;

	@Override
	@Transactional
	public LoginResponse signup(UserRequest userRequest) {
		userRequest.setEmail(normalizeEmail(userRequest.getEmail()));

		if (userRepository.existsByEmail(userRequest.getEmail())) {
			throw new EmailAlreadyExistsException("El correo electrónico ya está registrado");
		}

		PasswordPolicy.validate(userRequest.getPassword());

		if (!Boolean.TRUE.equals(userRequest.getTermsAccepted())) {
			throw new BusinessRuleException("Debes aceptar los términos y la política de privacidad");
		}

		String termsVersion = legalDocumentService.getActive("terms").getVersion();
		String privacyVersion = legalDocumentService.getActive("privacy").getVersion();

		User user = new User();
		user.setEmail(userRequest.getEmail());
		user.setPassword(passwordEncoder.encode(userRequest.getPassword()));
		user.setRole(Role.USER);

		String verificationToken = UUID.randomUUID().toString();
		user.setVerificationToken(verificationToken);
		user.setVerificationTokenExpiry(Instant.now().plusSeconds(86400));

		Account account = new Account();
		account.setType(userRequest.getAccountType());
		account.setUserName(userRequest.getUserName());
		account.setTermsAcceptedVersion(termsVersion);
		account.setPrivacyAcceptedVersion(privacyVersion);
		account.setTermsAcceptedAt(Instant.now());
		account.setOwner(user);

		user.setAccount(account);

		accountRepository.save(account);

		Profile profile = null;

		if (userRequest.getAccountType() == AccountType.MEMBER) {
			if (userRequest.getIdentity() == null || userRequest.getPreference() == null) {
				throw new BusinessRuleException("La identidad y la preferencia son obligatorias para cuentas miembro");
			}

			MemberPreference memberPreference = new MemberPreference();
			memberPreference.setUser(user);
			memberPreference.setIdentity(userRequest.getIdentity());
			memberPreference.setPreference(userRequest.getPreference());
			memberPreferenceRepository.save(memberPreference);
		} else {
			profile = new Profile();
			profile.setAccount(account);
			profile.setProfileName(userRequest.getUserName());
			profile.setStatus(ProfileStatus.DRAFT);
			profileRepository.save(profile);
		}

		emailService.sendVerificationEmail(userRequest.getEmail(), verificationToken);
		funnelService.record(FunnelService.SIGNUP_STARTED, account.getIdAccount(),
				profile == null ? null : profile.getId());
		if (profile != null) {
			funnelService.recordOnce(FunnelService.PROFILE_CREATED, account.getIdAccount(), profile.getId());
		}

		final String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
		final String refreshToken = refreshTokenService.createToken(user);

		return toLoginResponse(user, profile, token, refreshToken);
	}

	@Override
	@Transactional
	public LoginResponse login(String email, String password) {
		email = normalizeEmail(email);
		loginAttemptService.assertNotBlocked(email);

		User user = userRepository.findByEmail(email).orElse(null);

		if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
			loginAttemptService.recordFailure(email);
			throw new BadCredentialsException("Correo o contraseña incorrectos");
		}

		if (!user.isEnabled()) {
			throw new AccountDeactivatedException(
					"Tu cuenta está desactivada. Comunícate con soporte para recibir ayuda.");
		}

		if (!user.isEmailVerified()) {
			throw new EmailNotVerifiedException(
					"Verifica tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada para encontrar el enlace de verificación.");
		}

		loginAttemptService.recordSuccess(email);

		user.setLastLoginAt(Instant.now());
		userRepository.save(user);

		final String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());

		Profile profile = profileRepository
				.findFirstByAccount_IdAccountOrderByIdAsc(user.getAccount().getIdAccount())
				.orElse(null);

		final String refreshToken = refreshTokenService.createToken(user);

		return toLoginResponse(user, profile, token, refreshToken);
	}

	@Override
	public EmailValidationResponse validateEmail(String email) {
		boolean exits = userRepository.existsByEmail(normalizeEmail(email));
		return new EmailValidationResponse(exits, !exits);
	}

	@Override
	public MessageResponse verifyEmail(String token) {
		User user = userRepository.findByVerificationToken(token)
				.orElseThrow(() -> new InvalidTokenException("El token de verificación es inválido o ha vencido"));

		if (user.getVerificationTokenExpiry() == null || user.getVerificationTokenExpiry().isBefore(Instant.now())) {
			throw new InvalidTokenException("El enlace de verificación ha vencido. Solicita uno nuevo.");
		}
		user.setEmailVerified(true);
		user.setVerificationToken(null);
		user.setVerificationTokenExpiry(null);

		userRepository.save(user);

		activateCompletedProfile(user);

		return new MessageResponse("¡Correo verificado correctamente! Ya puedes iniciar sesión.");
	}

	@Override
	public MessageResponse resendVerificationEmail(String email) {
		email = normalizeEmail(email);
		User user = serviceUtils.getUserByEmailOrThrow(email);

		String verificationToken = UUID.randomUUID().toString();
		user.setVerificationToken(verificationToken);
		user.setVerificationTokenExpiry(Instant.now().plusSeconds(86400));

		userRepository.save(user);

		emailService.sendVerificationEmail(email, verificationToken);

		return new MessageResponse("Correo de verificación reenviado. Revisa tu bandeja de entrada.");
	}

	@Override
	public MessageResponse forgotPassword(String email) {
		email = normalizeEmail(email);
		User user = serviceUtils.getUserByEmailOrThrow(email);
		String resetToken = UUID.randomUUID().toString();
		user.setPasswordResetToken(resetToken);
		user.setPasswordResetTokenExpiry(Instant.now().plusSeconds(3600));

		userRepository.save(user);
		emailService.sendPasswordResetEmail(email, resetToken);

		return new MessageResponse("Correo de recuperación de contraseña enviado. Revisa tu bandeja de entrada.");
	}

	@Override
	public MessageResponse resetPassword(String token, String newPassword) {
		// TODO: reactivar cuando las cuentas antiguas estén migradas.
		// PasswordPolicy.validate(newPassword);

		User user = userRepository.findByPasswordResetToken(token)
				.orElseThrow(() -> new InvalidTokenException("El token de recuperación es inválido o ha vencido"));

		if (user.getPasswordResetTokenExpiry() == null || user.getPasswordResetTokenExpiry().isBefore(Instant.now())) {
			throw new InvalidTokenException("El token de recuperación ha vencido");
		}

		user.setPassword(passwordEncoder.encode(newPassword));
		user.setPasswordResetToken(null);
		user.setPasswordResetTokenExpiry(null);

		userRepository.save(user);

		return new MessageResponse("Contraseña actualizada correctamente. Ya puedes iniciar sesión con tu nueva contraseña.");
	}

	@Override
	public MessageResponse changePassword(String email, String currentPassword, String newPassword) {
		// TODO: reactivar cuando las cuentas antiguas estén migradas.
		// PasswordPolicy.validate(newPassword);

		User user = serviceUtils.getUserByEmailOrThrow(email);

		if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
			throw new InvalidCredentialsException("La contraseña actual es incorrecta");
		}

		user.setPassword(passwordEncoder.encode(newPassword));
		userRepository.save(user);

		return new MessageResponse("Contraseña actualizada correctamente");
	}

	@Override
	@Transactional(readOnly = true)
	public LoginResponse currentUser(String email) {
		User user = serviceUtils.getUserByEmailOrThrow(email);
		Profile profile = profileRepository
				.findFirstByAccount_IdAccountOrderByIdAsc(user.getAccount().getIdAccount())
				.orElse(null);
		return toLoginResponse(user, profile, null, null);
	}

	@Override
	@Transactional
	public LoginResponse refresh(String refreshToken) {
		RefreshTokenService.RotatedToken rotated = refreshTokenService.rotate(refreshToken);
		User user = rotated.user();

		final String accessToken = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
		Profile profile = profileRepository
				.findFirstByAccount_IdAccountOrderByIdAsc(user.getAccount().getIdAccount())
				.orElse(null);

		return toLoginResponse(user, profile, accessToken, rotated.refreshToken());
	}

	@Override
	@Transactional
	public MessageResponse logout(String refreshToken) {
		refreshTokenService.revoke(refreshToken);
		return new MessageResponse("Logged out successfully");
	}

	@Override
	@Transactional
	public MessageResponse deleteAccount(String email) {
		User user = serviceUtils.getUserByEmailOrThrow(email);
		Account account = user.getAccount();

		if (account == null) {
			userRepository.delete(user);
			return new MessageResponse("Account deleted successfully");
		}

		var profileIds = account.getProfiles().stream().map(Profile::getId).toList();
		if (!profileIds.isEmpty()) {
			profileStatusAuditRepository.deleteByProfile_IdIn(profileIds);
			profileVerificationAuditRepository.deleteByProfile_IdIn(profileIds);
		}

		refreshTokenRepository.deleteByUser(user);
		memberPreferenceRepository.deleteByUser(user);
		accountRepository.delete(account);

		return new MessageResponse("Account deleted successfully");
	}

	private LoginResponse toLoginResponse(User user, Profile profile, String token, String refreshToken) {
		boolean isMember = user.getAccount() != null
				&& user.getAccount().getType() == AccountType.MEMBER;

		return LoginResponse.builder()
				.token(token)
				.email(user.getEmail())
				.fullName(user.getAccount() != null ? user.getAccount().getUserName() : null)
				.role(user.getRole().name())
				.accountId(user.getAccount() != null ? user.getAccount().getIdAccount() : null)
				.profileId(profile != null ? profile.getId() : null)
				.profileComplete(isMember || (profile != null && (profile.getCompletedAt() != null
						|| com.webapplication.ss_app.util.ProfileCompleteness.isComplete(profile))))
				.emailVerified(user.isEmailVerified())
				.accountType(user.getAccount() != null ? user.getAccount().getType() : null)
				.refreshToken(refreshToken)
				.build();
	}

	private String normalizeEmail(String email) {
		return email == null ? null : email.trim().toLowerCase();
	}

	private void activateCompletedProfile(User user) {
		profileRepository.findFirstByAccount_IdAccountOrderByIdAsc(user.getAccount().getIdAccount())
				.filter(profile -> profile.getCompletedAt() != null
						&& profile.getVerificationLevel() != null
						&& profile.getVerificationLevel().canPublish())
				.ifPresent(profile -> {
					profile.setStatus(ProfileStatus.ACTIVE);
					profileRepository.save(profile);
					funnelService.recordOnce(FunnelService.PROFILE_PUBLISHED,
							user.getAccount().getIdAccount(), profile.getId());
				});
	}

}
