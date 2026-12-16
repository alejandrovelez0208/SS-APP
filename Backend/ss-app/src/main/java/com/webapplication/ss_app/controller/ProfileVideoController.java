package com.webapplication.ss_app.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.request.ProfileVideoResponseDto;
import com.webapplication.ss_app.service.impl.ProfileVideoService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Perfiles - Video", description = "Video publico opcional del perfil")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileVideoController {

	private final ProfileVideoService videoService;

	@PostMapping(value = "/{id:\\d+}/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProfileVideoResponseDto> upload(Authentication authentication, @PathVariable Long id,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(videoService.upload(authentication.getName(), id, file));
	}

	@DeleteMapping("/{id:\\d+}/video/{videoId:\\d+}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable Long id,
			@PathVariable Long videoId) {
		videoService.delete(authentication.getName(), id, videoId);
		return ResponseEntity.noContent().build();
	}
}
