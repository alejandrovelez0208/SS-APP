package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.request.AdminPhotoModerationRequest;
import com.webapplication.ss_app.dtos.response.AdminPhotoModerationDto;
import com.webapplication.ss_app.service.interfaz.AdminPhotoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Fotos", description = "Moderaci?n de fotos de perfil")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/photos")
@RequiredArgsConstructor
public class AdminPhotoController {

	private final AdminPhotoService adminPhotoService;

	@GetMapping
	public ResponseEntity<List<AdminPhotoModerationDto>> getAll(
			@RequestParam(required = false) ModerationStatus status) {
		return ResponseEntity.ok(adminPhotoService.getPhotos(status));
	}

	@PatchMapping("/{id:\\d+}/moderation")
	public ResponseEntity<AdminPhotoModerationDto> updateModeration(@PathVariable Long id,
			@Valid @RequestBody AdminPhotoModerationRequest request, Authentication authentication) {
		return ResponseEntity.ok(adminPhotoService.updateModeration(id, request.getStatus(), request.getReason(),
				authentication.getName()));
	}
}
