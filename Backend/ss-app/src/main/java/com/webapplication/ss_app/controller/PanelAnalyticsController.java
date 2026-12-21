package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.PanelAnalyticsOverviewDto;
import com.webapplication.ss_app.service.impl.PanelAnalyticsService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Analitica", description = "Vistas, clics, posicion y comparativa anonima")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/panel/analytics")
@RequiredArgsConstructor
public class PanelAnalyticsController {

	private final PanelAnalyticsService analyticsService;

	@GetMapping("/overview")
	public ResponseEntity<PanelAnalyticsOverviewDto> overview(Authentication authentication,
			@RequestParam Long profileId) {
		return ResponseEntity.ok(analyticsService.getOverview(authentication.getName(), profileId));
	}

	@GetMapping("/account")
	public ResponseEntity<com.webapplication.ss_app.dtos.response.PanelAnalyticsAccountDto> account(
			Authentication authentication) {
		return ResponseEntity.ok(analyticsService.getAccountOverview(authentication.getName()));
	}
}
