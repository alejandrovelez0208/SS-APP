package com.webapplication.ss_app.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.TransferStatus;
import com.webapplication.ss_app.dtos.request.TransferDecisionRequest;
import com.webapplication.ss_app.dtos.response.ProfileTransferDto;
import com.webapplication.ss_app.service.interfaz.ProfileTransferService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Transferencias", description = "Revisión de transferencias de perfil")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/profile-transfers")
@RequiredArgsConstructor
public class AdminProfileTransferController {

	private final ProfileTransferService transferService;

	@GetMapping
	public ResponseEntity<Page<ProfileTransferDto>> list(@RequestParam(required = false) TransferStatus status,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(transferService.listForAdmin(status, page, size));
	}

	@PatchMapping("/{id:\\d+}/decision")
	public ResponseEntity<ProfileTransferDto> decide(Authentication authentication, @PathVariable Long id,
			@RequestBody TransferDecisionRequest request) {
		return ResponseEntity.ok(transferService.adminDecide(id, request.isApproved(), request.getNote(),
				authentication.getName()));
	}
}
