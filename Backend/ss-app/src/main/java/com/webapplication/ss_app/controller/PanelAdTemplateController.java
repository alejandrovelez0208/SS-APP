package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.AdDescriptionTemplateDto;
import com.webapplication.ss_app.service.impl.AdTemplateService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Plantillas", description = "Plantillas de descripcion para anuncios")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/panel/ad-templates")
@RequiredArgsConstructor
public class PanelAdTemplateController {

	private final AdTemplateService templateService;

	@GetMapping
	public ResponseEntity<List<AdDescriptionTemplateDto>> list() {
		return ResponseEntity.ok(templateService.listActive());
	}
}