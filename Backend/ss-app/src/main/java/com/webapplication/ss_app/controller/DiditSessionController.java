package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.DiditSessionRequest;
import com.webapplication.ss_app.dtos.request.DiditRefreshRequest;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.dtos.response.VerificationSessionDto;
import com.webapplication.ss_app.service.impl.DiditVerificationService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Verificación - Didit", description = "Sesiones hosteadas de verificación")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/verification/didit")
@RequiredArgsConstructor
public class DiditSessionController {

	private final DiditVerificationService diditVerificationService;

	@PostMapping("/session")
	public ResponseEntity<VerificationSessionDto> createSession(Authentication authentication,
			@RequestBody(required = false) DiditSessionRequest request) {
		Long profileId = request == null ? null : request.getProfileId();
		return ResponseEntity
				.ok(diditVerificationService.createSession(authentication.getName(), profileId));
	}

	@PostMapping("/refresh")
	public ResponseEntity<VerificationDto> refresh(Authentication authentication,
			@jakarta.validation.Valid @RequestBody DiditRefreshRequest request) {
		return ResponseEntity.ok(
				diditVerificationService.refreshMyRequest(authentication.getName(), request.getRequestId()));
	}
}
