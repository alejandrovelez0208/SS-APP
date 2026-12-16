package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Vista previa", description = "Vista previa autenticada del anuncio")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfilePreviewController {

	private final PublicProfileService publicProfileService;

	@GetMapping("/{id:\\d+}/preview")
	public ResponseEntity<PublicProfileDetailDto> preview(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(publicProfileService.getPreview(authentication.getName(), id));
	}
}
