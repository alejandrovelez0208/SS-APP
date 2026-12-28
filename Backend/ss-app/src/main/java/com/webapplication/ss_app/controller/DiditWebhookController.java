package com.webapplication.ss_app.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.security.DiditWebhookVerifier;
import com.webapplication.ss_app.service.impl.AdminAlertService;
import com.webapplication.ss_app.service.impl.DiditVerificationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/**
 * Receptor público de webhooks de Didit. No usa autenticación JWT: la
 * autenticidad se comprueba con la firma HMAC del proveedor.
 */
@Tag(name = "Verificación - Didit webhook", description = "Callback firmado de Didit")
@RestController
@RequestMapping("/api/verification/provider/didit")
@RequiredArgsConstructor
public class DiditWebhookController {

	private final DiditWebhookVerifier verifier;

	private final DiditVerificationService diditVerificationService;

	private final AdminAlertService adminAlertService;

	@PostMapping("/webhook")
	public ResponseEntity<Void> receive(@RequestBody byte[] body, HttpServletRequest request) {
		if (!verifier.isValid(body, request)) {
			adminAlertService.recordWebhookFailure("Firma o timestamp inválido");
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}

		diditVerificationService.handleWebhook(body);
		return ResponseEntity.ok().build();
	}
}
