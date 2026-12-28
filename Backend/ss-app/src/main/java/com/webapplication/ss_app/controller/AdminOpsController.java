package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.DiditBalanceUpdateRequest;
import com.webapplication.ss_app.dtos.response.AdminTodayDto;
import com.webapplication.ss_app.dtos.response.DiditBalanceDto;
import com.webapplication.ss_app.service.impl.AdminOpsService;
import com.webapplication.ss_app.service.impl.DiditCreditService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Operación", description = "Bandeja Hoy y saldo Didit")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminOpsController {

	private final AdminOpsService adminOpsService;
	private final DiditCreditService diditCreditService;

	@GetMapping("/ops/today")
	public ResponseEntity<AdminTodayDto> today() {
		return ResponseEntity.ok(adminOpsService.today());
	}

	@GetMapping("/didit/balance")
	public ResponseEntity<DiditBalanceDto> diditBalance() {
		return ResponseEntity.ok(diditCreditService.status());
	}

	@PutMapping("/didit/balance")
	public ResponseEntity<DiditBalanceDto> updateDiditBalance(Authentication authentication,
			@RequestBody DiditBalanceUpdateRequest request) {
		return ResponseEntity.ok(diditCreditService.update(request, authentication.getName()));
	}
}
