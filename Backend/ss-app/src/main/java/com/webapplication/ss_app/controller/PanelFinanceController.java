package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.BoostPurchaseRequest;
import com.webapplication.ss_app.dtos.response.BoostDto;
import com.webapplication.ss_app.dtos.response.CreditSummaryDto;
import com.webapplication.ss_app.service.impl.BoostService;
import com.webapplication.ss_app.service.impl.CreditService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Créditos y destacados", description = "Saldo y compra de destacados")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PanelFinanceController {

	private final CreditService creditService;

	private final BoostService boostService;

	@GetMapping("/credits/me")
	public ResponseEntity<CreditSummaryDto> balance(Authentication authentication) {
		return ResponseEntity.ok(creditService.summary(authentication.getName()));
	}

	@GetMapping("/panel/boosts/me")
	public ResponseEntity<List<BoostDto>> myBoosts(Authentication authentication) {
		return ResponseEntity.ok(boostService.myBoosts(authentication.getName()));
	}

	@PostMapping("/panel/boosts")
	public ResponseEntity<BoostDto> purchase(Authentication authentication,
			@Valid @RequestBody BoostPurchaseRequest request) {
		return ResponseEntity.ok(
				boostService.purchase(authentication.getName(), request.getProfileId(), request.getDays()));
	}
}
