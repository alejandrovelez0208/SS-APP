package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.AdminSubscriptionUpdateRequest;
import com.webapplication.ss_app.dtos.response.PlanDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Suscripciones", description = "Planes comerciales y suscripción de la cuenta")
@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

	private final SubscriptionService subscriptionService;

	@GetMapping("/plans")
	public ResponseEntity<List<PlanDto>> getPlans() {
		return ResponseEntity.ok(subscriptionService.getPlans());
	}

	@GetMapping("/me")
	@SecurityRequirement(name = "bearerAuth")
	public ResponseEntity<SubscriptionDto> getMySubscription(Authentication authentication) {
		return ResponseEntity.ok(subscriptionService.getMySubscription(authentication.getName()));
	}
}
