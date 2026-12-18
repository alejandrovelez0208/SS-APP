package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.AdminCreditGrantRequest;
import com.webapplication.ss_app.dtos.request.AdminPlanUpdateRequest;
import com.webapplication.ss_app.dtos.response.CreditSummaryDto;
import com.webapplication.ss_app.dtos.response.PublicPlanDto;
import com.webapplication.ss_app.service.impl.CreditService;
import com.webapplication.ss_app.service.impl.PlanCatalogService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Finanzas", description = "Planes y créditos")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminFinanceController {

	private final PlanCatalogService planCatalogService;

	private final CreditService creditService;

	@GetMapping("/plans")
	public ResponseEntity<List<PublicPlanDto>> listPlans() {
		return ResponseEntity.ok(planCatalogService.listAll());
	}

	@PatchMapping("/plans/{code}")
	public ResponseEntity<PublicPlanDto> updatePlan(@PathVariable String code,
			@RequestBody AdminPlanUpdateRequest request) {
		return ResponseEntity.ok(planCatalogService.update(code, request));
	}

	@PostMapping("/credits/grant")
	public ResponseEntity<CreditSummaryDto> grant(Authentication authentication,
			@Valid @RequestBody AdminCreditGrantRequest request) {
		return ResponseEntity.ok(creditService.grant(request.getAccountId(), request.getCredits(),
				request.getReason(), authentication.getName()));
	}
}
