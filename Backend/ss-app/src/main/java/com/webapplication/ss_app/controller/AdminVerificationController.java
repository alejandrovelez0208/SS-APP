package com.webapplication.ss_app.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.request.AdminVerificationDecisionRequest;
import com.webapplication.ss_app.dtos.request.AdminVerificationEscalationRequest;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.service.interfaz.IdentityVerificationService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Verificaciones", description = "Cola de revisión de identidad y edad")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/verifications")
@RequiredArgsConstructor
public class AdminVerificationController {

	private final IdentityVerificationService verificationService;

	@GetMapping
	public ResponseEntity<Page<VerificationDto>> list(@RequestParam(required = false) VerificationRequestStatus status,
			@RequestParam(required = false) VerificationLevel level,
			@RequestParam(required = false) Boolean escalated, @RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(verificationService.listForAdmin(status, level, escalated, search, page, size));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<VerificationDto> detail(@PathVariable Long id) {
		return ResponseEntity.ok(verificationService.getForAdmin(id));
	}

	@GetMapping("/{id:\\d+}/documents/{documentId:\\d+}")
	public ResponseEntity<byte[]> document(@PathVariable Long id, @PathVariable Long documentId) {
		VerificationDocumentContent content = verificationService.downloadDocument(id, documentId);
		String contentType = content.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE
				: content.getContentType();

		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(contentType))
				.header("Content-Disposition", "inline; filename=\"verification-document\"")
				.body(content.getContent());
	}

	@PatchMapping("/{id:\\d+}/escalation")
	public ResponseEntity<VerificationDto> escalate(@PathVariable Long id,
			@RequestBody(required = false) AdminVerificationEscalationRequest request,
			Authentication authentication) {
		String reason = request == null ? null : request.getReason();
		return ResponseEntity.ok(verificationService.escalate(id, reason, authentication.getName()));
	}

	@PatchMapping("/{id:\\d+}/decision")
	public ResponseEntity<VerificationDto> decide(@PathVariable Long id,
			@Valid @RequestBody AdminVerificationDecisionRequest request, Authentication authentication) {
		return ResponseEntity.ok(verificationService.decide(id, request.getStatus(), request.getReason(),
				authentication.getName()));
	}
}
