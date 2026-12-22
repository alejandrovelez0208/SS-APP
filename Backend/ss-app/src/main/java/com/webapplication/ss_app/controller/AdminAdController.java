package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.request.AdminAdRejectRequest;
import com.webapplication.ss_app.dtos.response.AdResponseDto;
import com.webapplication.ss_app.service.impl.AdService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Anuncios", description = "Aprobación o rechazo de anuncios en revisión")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/listings")
@RequiredArgsConstructor
public class AdminAdController {

	private final AdService adService;

	@GetMapping
	public ResponseEntity<List<AdResponseDto>> list(
			@RequestParam(required = false, defaultValue = "PENDING_REVIEW") AdStatus status) {
		return ResponseEntity.ok(adService.listByStatusForAdmin(status));
	}

	@PatchMapping("/{id:\\d+}/approve")
	public ResponseEntity<AdResponseDto> approve(@PathVariable Long id) {
		return ResponseEntity.ok(adService.approve(id));
	}

	@PatchMapping("/{id:\\d+}/reject")
	public ResponseEntity<AdResponseDto> reject(@PathVariable Long id,
			@RequestBody(required = false) AdminAdRejectRequest request) {
		return ResponseEntity.ok(adService.reject(id, request == null ? null : request.getReason()));
	}
}
