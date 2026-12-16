package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.WeeklyNotificationRequest;
import com.webapplication.ss_app.dtos.response.WeeklyNotificationDto;
import com.webapplication.ss_app.service.impl.WeeklySummaryService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Notificaciones", description = "Preferencia de resumen semanal")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/panel/notifications/weekly")
@RequiredArgsConstructor
public class PanelNotificationController {

	private final WeeklySummaryService weeklySummaryService;

	@GetMapping
	public ResponseEntity<WeeklyNotificationDto> get(Authentication authentication) {
		return ResponseEntity.ok(weeklySummaryService.get(authentication.getName()));
	}

	@PostMapping
	public ResponseEntity<WeeklyNotificationDto> set(Authentication authentication,
			@Valid @RequestBody WeeklyNotificationRequest request) {
		return ResponseEntity.ok(weeklySummaryService.set(authentication.getName(), request.getOptIn(),
				request.getWhatsappOptIn()));
	}
}
