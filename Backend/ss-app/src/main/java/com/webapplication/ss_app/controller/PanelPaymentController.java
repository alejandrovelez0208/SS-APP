package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.PaymentOrderDto;
import com.webapplication.ss_app.service.impl.PaymentOrderService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Pagos", description = "Órdenes de pago manuales")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/credits/orders")
@RequiredArgsConstructor
public class PanelPaymentController {

	private final PaymentOrderService paymentOrderService;

	@GetMapping("/me")
	public ResponseEntity<List<PaymentOrderDto>> myOrders(Authentication authentication) {
		return ResponseEntity.ok(paymentOrderService.myOrders(authentication.getName()));
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<PaymentOrderDto> create(Authentication authentication,
			@RequestParam Long packId, @RequestParam(value = "file", required = false) MultipartFile file,
			@RequestParam(required = false) String note) {
		return ResponseEntity.ok(paymentOrderService.create(authentication.getName(), packId, file, note));
	}

	@PostMapping(path = "/plan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<PaymentOrderDto> createPlan(Authentication authentication,
			@RequestParam String planCode, @RequestParam(defaultValue = "1") int periodMonths,
			@RequestParam(value = "file", required = false) MultipartFile file,
			@RequestParam(required = false) String note) {
		return ResponseEntity.ok(
				paymentOrderService.createPlanOrder(authentication.getName(), planCode, periodMonths, file, note));
	}
}
