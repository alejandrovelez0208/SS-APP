package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.ChangePasswordRequest;
import com.webapplication.ss_app.dtos.request.EmailRequest;
import com.webapplication.ss_app.dtos.request.LoginRequest;
import com.webapplication.ss_app.dtos.request.RefreshTokenRequest;
import com.webapplication.ss_app.dtos.request.ResetPasswordRequest;
import com.webapplication.ss_app.dtos.request.UserRequest;
import com.webapplication.ss_app.dtos.response.EmailValidationResponse;
import com.webapplication.ss_app.dtos.response.LoginResponse;
import com.webapplication.ss_app.dtos.response.MessageResponse;
import com.webapplication.ss_app.service.interfaz.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Tag(name = "Auth", description = "Registro, login, verificaci?n y recuperaci?n de contrase?a")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	@PostMapping("/signup")
	public ResponseEntity<LoginResponse> register(@Valid @RequestBody UserRequest userRequest) {
		return ResponseEntity.ok(authService.signup(userRequest));
	}

	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
		LoginResponse response = authService.login(loginRequest.getEmail(), loginRequest.getPassword());
		return ResponseEntity.ok(response);
	}

	@GetMapping("/validate-email")
	public ResponseEntity<EmailValidationResponse> validateEmail(@RequestParam String email) {
		return ResponseEntity.ok(authService.validateEmail(email));
	}

	@GetMapping("/verify-email")
	public ResponseEntity<MessageResponse> verifyEmail(@RequestParam String token) {
		return ResponseEntity.ok(authService.verifyEmail(token));
	}

	@PostMapping("/resend-verification")
	public ResponseEntity<MessageResponse> resendVerification(@Valid @RequestBody EmailRequest emailRequest) {
		return ResponseEntity.ok(authService.resendVerificationEmail(emailRequest.getEmail()));
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody EmailRequest emailRequest) {
		return ResponseEntity.ok(authService.forgotPassword(emailRequest.getEmail()));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<MessageResponse> resetPassword(
			@Valid @RequestBody ResetPasswordRequest resetPasswordRequest) {
		return ResponseEntity
				.ok(authService.resetPassword(resetPasswordRequest.getToken(), resetPasswordRequest.getNewPassword()));
	}

	@PostMapping("/change-password")
	public ResponseEntity<?> changePassword(Authentication authentication,
			@Valid @RequestBody ChangePasswordRequest changePasswordRequest) {

		String email = authentication.getName();

		return ResponseEntity.ok(authService.changePassword(email, changePasswordRequest.getCurrentPassword(),
				changePasswordRequest.getNewPassword()));
	}

	@GetMapping("current-user")
	public ResponseEntity<LoginResponse> currentUser(Authentication authentication) {
		String email = authentication.getName();
		return ResponseEntity.ok(authService.currentUser(email));
	}

	@PostMapping("/refresh")
	public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
	}

	@PostMapping("/logout")
	public ResponseEntity<MessageResponse> logout(@Valid @RequestBody RefreshTokenRequest request) {
		return ResponseEntity.ok(authService.logout(request.getRefreshToken()));
	}

	@DeleteMapping("/account")
	public ResponseEntity<MessageResponse> deleteAccount(Authentication authentication) {
		return ResponseEntity.ok(authService.deleteAccount(authentication.getName()));
	}
}
