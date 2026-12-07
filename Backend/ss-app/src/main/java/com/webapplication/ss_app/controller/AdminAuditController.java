package com.webapplication.ss_app.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.ModerationAuditDto;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Auditoría", description = "Auditoría de acciones de moderación")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
public class AdminAuditController {

	private final ModerationAuditService auditService;

	@GetMapping
	public ResponseEntity<Page<ModerationAuditDto>> list(@RequestParam(required = false) String action,
			@RequestParam(required = false) String targetType, @RequestParam(required = false) String actor,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(auditService.list(action, targetType, actor, page, size));
	}
}
