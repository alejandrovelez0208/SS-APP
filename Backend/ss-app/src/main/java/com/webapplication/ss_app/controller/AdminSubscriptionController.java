package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.AdminSubscriptionUpdateRequest;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Suscripciones", description = "Asignación de planes a cuentas")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/subscriptions")
@RequiredArgsConstructor
public class AdminSubscriptionController {

	private final SubscriptionService subscriptionService;

	@PutMapping("/{accountId:\\d+}")
	public ResponseEntity<SubscriptionDto> assignPlan(@PathVariable Long accountId,
			@Valid @RequestBody AdminSubscriptionUpdateRequest request) {
		return ResponseEntity.ok(subscriptionService.assignPlan(accountId, request.getPlanCode(),
				request.getStatus(), request.getEndsAt()));
	}
}
