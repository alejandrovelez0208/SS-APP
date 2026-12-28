package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.ModerationTakedownDto;
import com.webapplication.ss_app.service.impl.ModerationTakedownService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Bajas", description = "Auditoria y restauracion de bajas")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/takedowns")
@RequiredArgsConstructor
public class AdminTakedownController {
	private final ModerationTakedownService service;

	@GetMapping
	public ResponseEntity<List<ModerationTakedownDto>> list() {
		return ResponseEntity.ok(service.list());
	}

	@PostMapping("/{id:\\d+}/restore")
	public ResponseEntity<ModerationTakedownDto> restore(@PathVariable Long id, Authentication authentication) {
		return ResponseEntity.ok(service.restore(id, authentication.getName()));
	}
}
