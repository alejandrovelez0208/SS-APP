package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.ZoneDto;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Público - Zonas", description = "Zonas activas del directorio")
@RestController
@RequestMapping("/api/public/zones")
@RequiredArgsConstructor
public class PublicZoneController {

	private final PublicProfileService publicProfileService;

	@GetMapping
	public ResponseEntity<List<ZoneDto>> list() {
		return ResponseEntity.ok(publicProfileService.getActiveZones());
	}
}
