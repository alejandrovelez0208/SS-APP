package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.PaymentOrderDecisionRequest;
import com.webapplication.ss_app.dtos.response.PaymentOrderDto;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.service.impl.PaymentOrderService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Pagos", description = "Aprobación de órdenes de pago")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/payment-orders")
@RequiredArgsConstructor
public class AdminPaymentController {

	private final PaymentOrderService paymentOrderService;

	@GetMapping
	public ResponseEntity<List<PaymentOrderDto>> list(@RequestParam(required = false) String status) {
		return ResponseEntity.ok(paymentOrderService.listAdmin(status));
	}

	@PatchMapping("/{id:\\d+}")
	public ResponseEntity<PaymentOrderDto> decide(Authentication authentication, @PathVariable Long id,
			@RequestBody PaymentOrderDecisionRequest request) {
		return ResponseEntity.ok(paymentOrderService.decide(id, request.isApproved(), request.getNote(),
				authentication.getName()));
	}

	@GetMapping("/{id:\\d+}/proof")
	public ResponseEntity<byte[]> proof(@PathVariable Long id) {
		VerificationDocumentContent content = paymentOrderService.proof(id);
		return ResponseEntity.ok().contentType(MediaType.parseMediaType(content.getContentType()))
				.body(content.getContent());
	}
}
