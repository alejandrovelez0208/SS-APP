package com.webapplication.ss_app.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.AgeCheckResultDto;
import com.webapplication.ss_app.service.impl.AgeEstimationService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Verificación - Edad", description = "Estimación de edad con selfie")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/verification/age")
@RequiredArgsConstructor
public class AgeEstimationController {

	private final AgeEstimationService ageEstimationService;

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AgeCheckResultDto> check(Authentication authentication,
			@RequestParam("file") MultipartFile file,
			@RequestParam(required = false) Long profileId) {
		return ResponseEntity.ok(ageEstimationService.check(authentication.getName(), profileId, file));
	}
}
