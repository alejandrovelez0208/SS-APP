package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.request.AdminSubscriptionUpdateRequest;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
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

	private final ModerationAuditService moderationAuditService;

	@PutMapping("/{accountId:\\d+}")
	public ResponseEntity<SubscriptionDto> assignPlan(@PathVariable Long accountId,
			@Valid @RequestBody AdminSubscriptionUpdateRequest request, Authentication authentication) {
		PlanCode planCode = PlanCode.fromCode(request.getPlanCode());
		if (planCode == null) {
			throw new BusinessRuleException("Plan no válido: " + request.getPlanCode());
		}
		SubscriptionDto assigned = subscriptionService.assignPlan(accountId, planCode, request.getStatus(),
				request.getEndsAt());
		String actor = authentication == null ? "admin" : authentication.getName();
		moderationAuditService.record(actor, "PLAN_ASSIGNED_MANUAL", "ACCOUNT", String.valueOf(accountId),
				planCode.name() + " " + assigned.getStatus());
		return ResponseEntity.ok(assigned);
	}
}
