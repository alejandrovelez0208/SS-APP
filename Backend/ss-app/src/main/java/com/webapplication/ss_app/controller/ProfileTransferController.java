package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.ProfileTransferRequestDto;
import com.webapplication.ss_app.dtos.request.TransferDecisionRequest;
import com.webapplication.ss_app.dtos.request.TransferEscalationRequest;
import com.webapplication.ss_app.dtos.response.ProfileTransferDto;
import com.webapplication.ss_app.service.interfaz.ProfileTransferService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Transferencia de perfiles", description = "Mover un perfil entre cuentas con aprobación")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/profile-transfers")
@RequiredArgsConstructor
public class ProfileTransferController {

	private final ProfileTransferService transferService;

	@PostMapping
	public ResponseEntity<ProfileTransferDto> request(Authentication authentication,
			@Valid @RequestBody ProfileTransferRequestDto request) {
		return ResponseEntity.ok(
				transferService.request(authentication.getName(), request.getProfileId(), request.getReason()));
	}

	@GetMapping("/incoming")
	public ResponseEntity<List<ProfileTransferDto>> incoming(Authentication authentication) {
		return ResponseEntity.ok(transferService.getIncoming(authentication.getName()));
	}

	@GetMapping("/outgoing")
	public ResponseEntity<List<ProfileTransferDto>> outgoing(Authentication authentication) {
		return ResponseEntity.ok(transferService.getOutgoing(authentication.getName()));
	}

	@PatchMapping("/{id:\\d+}/decision")
	public ResponseEntity<ProfileTransferDto> decide(Authentication authentication, @PathVariable Long id,
			@RequestBody TransferDecisionRequest request) {
		return ResponseEntity.ok(transferService.decide(authentication.getName(), id, request.isApproved(),
				request.getNote()));
	}

	@PatchMapping("/{id:\\d+}/escalation")
	public ResponseEntity<ProfileTransferDto> escalate(Authentication authentication, @PathVariable Long id,
			@RequestBody(required = false) TransferEscalationRequest request) {
		String reason = request == null ? null : request.getReason();
		return ResponseEntity.ok(transferService.escalate(authentication.getName(), id, reason));
	}
}
