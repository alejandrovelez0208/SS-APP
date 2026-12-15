package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.request.CreateProfileRequest;
import com.webapplication.ss_app.dtos.request.ProfileStatusRequest;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileResponse;
import com.webapplication.ss_app.service.interfaz.ProfileService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Perfiles", description = "Perfiles del usuario autenticado")
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileController {

	private final ProfileService profileService;

	private final com.webapplication.ss_app.service.impl.ProfileReadinessService readinessService;

	@GetMapping("/readiness")
	public ResponseEntity<com.webapplication.ss_app.dtos.response.ProfileReadinessDto> readiness(
			Authentication authentication,
			@RequestParam(required = false) Long profileId) {
		return ResponseEntity.ok(readinessService.getReadiness(authentication.getName(), profileId));
	}

	@GetMapping
	public ResponseEntity<List<ProfileResponse>> getMyProfiles(Authentication authentication) {
		return ResponseEntity.ok(profileService.getMyProfiles(authentication.getName()));
	}

	@PostMapping
	public ResponseEntity<ProfileResponse> createProfile(Authentication authentication,
			@Valid @RequestBody CreateProfileRequest request) {
		return ResponseEntity.ok(profileService.createProfile(authentication.getName(), request.getProfileName()));
	}

	@PatchMapping("/{id:\\d+}")
	public ResponseEntity<ProfileResponse> updateProfile(Authentication authentication, @PathVariable Long id,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(profileService.updateProfile(authentication.getName(), id, request));
	}

	@PostMapping("/{id:\\d+}/complete")
	public ResponseEntity<ProfileResponse> completeProfile(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(profileService.completeProfile(authentication.getName(), id));
	}

	@PatchMapping("/{id:\\d+}/status")
	public ResponseEntity<ProfileResponse> updateProfileStatus(Authentication authentication, @PathVariable Long id,
			@Valid @RequestBody ProfileStatusRequest request) {
		return ResponseEntity.ok(profileService.updateProfileStatus(authentication.getName(), id, request.getStatus()));
	}

	@PostMapping(value = "/{id:\\d+}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProfileResponse> addPhoto(Authentication authentication, @PathVariable Long id,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(profileService.addPhoto(authentication.getName(), id, file));
	}

	@DeleteMapping("/{id:\\d+}/photos/{photoId}")
	public ResponseEntity<ProfileResponse> removePhoto(Authentication authentication, @PathVariable Long id,
			@PathVariable Long photoId) {
		return ResponseEntity.ok(profileService.removePhoto(authentication.getName(), id, photoId));
	}

	@PatchMapping("/{id:\\d+}/photos/{photoId}/cover")
	public ResponseEntity<ProfileResponse> setPhotoCover(Authentication authentication, @PathVariable Long id,
			@PathVariable Long photoId) {
		return ResponseEntity.ok(profileService.setPhotoCover(authentication.getName(), id, photoId));
	}

	@GetMapping("/me")
	public ResponseEntity<ProfileResponse> getMyProfile(Authentication authentication) {
		return ResponseEntity.ok(profileService.getMyProfile(authentication.getName()));
	}

	@PatchMapping("/me")
	public ResponseEntity<ProfileResponse> updateMyProfile(Authentication authentication,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(profileService.updateMyProfile(authentication.getName(), request));
	}

	@PostMapping("/me/complete")
	public ResponseEntity<ProfileResponse> completeMyProfile(Authentication authentication) {
		return ResponseEntity.ok(profileService.completeMyProfile(authentication.getName()));
	}

	@PatchMapping("/me/status")
	public ResponseEntity<ProfileResponse> updateMyProfileStatus(Authentication authentication,
			@Valid @RequestBody ProfileStatusRequest request) {
		return ResponseEntity.ok(profileService.updateMyProfileStatus(authentication.getName(), request.getStatus()));
	}

	@PostMapping(value = "/me/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProfileResponse> addMyPhoto(Authentication authentication,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(profileService.addMyPhoto(authentication.getName(), file));
	}

	@DeleteMapping("/me/photos/{photoId}")
	public ResponseEntity<ProfileResponse> removeMyPhoto(Authentication authentication,
			@PathVariable Long photoId) {
		return ResponseEntity.ok(profileService.removeMyPhoto(authentication.getName(), photoId));
	}

	@PatchMapping("/me/photos/{photoId}/cover")
	public ResponseEntity<ProfileResponse> setMyPhotoCover(Authentication authentication,
			@PathVariable Long photoId) {
		return ResponseEntity.ok(profileService.setMyPhotoCover(authentication.getName(), photoId));
	}
}
