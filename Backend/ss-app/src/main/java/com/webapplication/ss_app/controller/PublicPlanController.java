package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.response.CreditPackDto;
import com.webapplication.ss_app.dtos.response.PublicPlanDto;
import com.webapplication.ss_app.service.impl.CreditService;
import com.webapplication.ss_app.service.impl.PlanCatalogService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Público - Planes", description = "Planes y packs de créditos")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicPlanController {

	private final PlanCatalogService planCatalogService;

	private final CreditService creditService;

	@GetMapping("/plans")
	public ResponseEntity<List<PublicPlanDto>> plans(
			@RequestParam(required = false) AccountType accountType) {
		return ResponseEntity.ok(planCatalogService.listActiveFor(accountType));
	}

	@GetMapping("/credit-packs")
	public ResponseEntity<List<CreditPackDto>> packs() {
		return ResponseEntity.ok(creditService.packs());
	}
}
