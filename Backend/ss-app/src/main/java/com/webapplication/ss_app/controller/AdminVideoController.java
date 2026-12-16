package com.webapplication.ss_app.controller;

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
import com.webapplication.ss_app.dtos.request.ProfileVideoResponseDto;
import com.webapplication.ss_app.service.impl.ProfileVideoService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Videos", description = "Cola de moderacion de videos de perfil")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/videos")
@RequiredArgsConstructor
public class AdminVideoController {

	private final ProfileVideoService videoService;

	@GetMapping
	public ResponseEntity<List<ProfileVideoResponseDto>> list(
			@RequestParam(required = false) ModerationStatus status) {
		return ResponseEntity.ok(videoService.listForAdmin(status));
	}

	@PatchMapping("/{id:\\d+}/moderation")
	public ResponseEntity<ProfileVideoResponseDto> moderate(Authentication authentication, @PathVariable Long id,
			@Valid @RequestBody AdminPhotoModerationRequest request) {
		return ResponseEntity.ok(videoService.moderate(id, request.getStatus(), request.getReason(),
				authentication.getName()));
	}
}
