package com.webapplication.ss_app.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;
import com.webapplication.ss_app.dtos.request.VerificationAppealRequest;
import com.webapplication.ss_app.dtos.response.VerificationAppealDto;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.dtos.response.VerificationOverviewDto;

import jakarta.validation.Valid;
import com.webapplication.ss_app.service.interfaz.IdentityVerificationService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Verificación", description = "Verificación de identidad y edad del anunciante")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class VerificationController {

	private final IdentityVerificationService verificationService;

	@GetMapping("/me")
	public ResponseEntity<VerificationOverviewDto> getMyVerification(Authentication authentication) {
		return ResponseEntity.ok(verificationService.getMyOverview(authentication.getName()));
	}

	@PostMapping(value = "/account", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<VerificationDto> submitAccountVerification(Authentication authentication,
			@RequestParam IdentityDocumentType documentType,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
			@RequestParam("documentFront") MultipartFile documentFront,
			@RequestParam(value = "documentBack", required = false) MultipartFile documentBack,
			@RequestParam("selfie") MultipartFile selfie) {
		return ResponseEntity.ok(verificationService.submitAccountVerification(authentication.getName(),
				documentType, birthDate, documentFront, documentBack, selfie));
	}

	@PostMapping(value = "/profiles/{id:\\d+}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<VerificationDto> submitProfileVerification(Authentication authentication,
			@PathVariable Long id,
			@RequestParam(defaultValue = "v1") String consentVersion,
			@RequestParam IdentityDocumentType documentType,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
			@RequestParam("documentFront") MultipartFile documentFront,
			@RequestParam(value = "documentBack", required = false) MultipartFile documentBack,
			@RequestParam("selfie") MultipartFile selfie) {
		return ResponseEntity.ok(verificationService.submitProfileVerification(authentication.getName(), id,
				consentVersion, documentType, birthDate, documentFront, documentBack, selfie));
	}

	@PostMapping("/profiles/{id:\\d+}/consent/revoke")
	public ResponseEntity<Void> revokeConsent(Authentication authentication, @PathVariable Long id) {
		verificationService.revokeConsent(authentication.getName(), id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/requests/{id:\\d+}/appeal")
	public ResponseEntity<VerificationAppealDto> appeal(Authentication authentication, @PathVariable Long id,
			@Valid @RequestBody VerificationAppealRequest request) {
		return ResponseEntity.ok(verificationService.submitAppeal(authentication.getName(), id, request.getReason()));
	}
}
