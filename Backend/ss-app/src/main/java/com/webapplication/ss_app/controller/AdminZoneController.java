package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.ZoneActiveRequest;
import com.webapplication.ss_app.dtos.response.AdminZoneDto;
import com.webapplication.ss_app.service.impl.AdminZoneService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Zonas", description = "Listado y visibilidad de zonas del sitio")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/zones")
@RequiredArgsConstructor
public class AdminZoneController {

	private final AdminZoneService adminZoneService;

	@GetMapping
	public ResponseEntity<List<AdminZoneDto>> list() {
		return ResponseEntity.ok(adminZoneService.listAll());
	}

	@PatchMapping("/{id:\\d+}/active")
	public ResponseEntity<AdminZoneDto> setActive(@PathVariable Long id,
			@Valid @RequestBody ZoneActiveRequest request) {
		return ResponseEntity.ok(adminZoneService.setActive(id, request.getActive()));
	}
}
