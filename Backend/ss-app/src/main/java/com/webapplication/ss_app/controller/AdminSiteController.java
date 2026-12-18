package com.webapplication.ss_app.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.request.AdDescriptionTemplateRequest;
import com.webapplication.ss_app.dtos.request.AppOptionRequest;
import com.webapplication.ss_app.dtos.request.BoostOptionRequest;
import com.webapplication.ss_app.dtos.request.LegalDocumentRequest;
import com.webapplication.ss_app.dtos.response.AdDescriptionTemplateDto;
import com.webapplication.ss_app.dtos.response.AppOptionDto;
import com.webapplication.ss_app.dtos.response.BoostOptionDto;
import com.webapplication.ss_app.dtos.response.LegalDocumentDto;
import com.webapplication.ss_app.service.impl.AdTemplateService;
import com.webapplication.ss_app.service.impl.AppOptionService;
import com.webapplication.ss_app.service.impl.BoostOptionService;
import com.webapplication.ss_app.service.impl.LegalDocumentService;
import com.webapplication.ss_app.service.impl.SiteConfigService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Sitio", description = "Configuracion, contenido legal, plantillas, boosts y opciones")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/site")
@RequiredArgsConstructor
public class AdminSiteController {

	private final SiteConfigService siteConfigService;

	private final LegalDocumentService legalDocumentService;

	private final AdTemplateService templateService;

	private final BoostOptionService boostOptionService;

	private final AppOptionService appOptionService;

	@GetMapping("/settings")
	public ResponseEntity<Map<String, String>> settings() {
		return ResponseEntity.ok(siteConfigService.getSettings());
	}

	@PutMapping("/settings")
	public ResponseEntity<Map<String, String>> updateSettings(@RequestBody Map<String, String> settings) {
		return ResponseEntity.ok(siteConfigService.updateSettings(settings));
	}

	@GetMapping("/legal-documents")
	public ResponseEntity<List<LegalDocumentDto>> legalDocuments() {
		return ResponseEntity.ok(legalDocumentService.listAll());
	}

	@PutMapping("/legal-documents/{slug}")
	public ResponseEntity<LegalDocumentDto> upsertLegalDocument(@PathVariable String slug,
			@Valid @RequestBody LegalDocumentRequest request) {
		return ResponseEntity.ok(legalDocumentService.upsert(slug, request));
	}

	@DeleteMapping("/legal-documents/{slug}")
	public ResponseEntity<Void> deleteLegalDocument(@PathVariable String slug) {
		legalDocumentService.delete(slug);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/ad-templates")
	public ResponseEntity<List<AdDescriptionTemplateDto>> templates() {
		return ResponseEntity.ok(templateService.listAll());
	}

	@PostMapping("/ad-templates")
	public ResponseEntity<AdDescriptionTemplateDto> createTemplate(
			@Valid @RequestBody AdDescriptionTemplateRequest request) {
		return ResponseEntity.ok(templateService.create(request));
	}

	@PutMapping("/ad-templates/{id:\\d+}")
	public ResponseEntity<AdDescriptionTemplateDto> updateTemplate(@PathVariable Long id,
			@Valid @RequestBody AdDescriptionTemplateRequest request) {
		return ResponseEntity.ok(templateService.update(id, request));
	}

	@DeleteMapping("/ad-templates/{id:\\d+}")
	public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
		templateService.delete(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/boost-options")
	public ResponseEntity<List<BoostOptionDto>> boostOptions() {
		return ResponseEntity.ok(boostOptionService.listAll());
	}

	@PostMapping("/boost-options")
	public ResponseEntity<BoostOptionDto> createBoostOption(@Valid @RequestBody BoostOptionRequest request) {
		return ResponseEntity.ok(boostOptionService.create(request));
	}

	@PutMapping("/boost-options/{id:\\d+}")
	public ResponseEntity<BoostOptionDto> updateBoostOption(@PathVariable Long id,
			@Valid @RequestBody BoostOptionRequest request) {
		return ResponseEntity.ok(boostOptionService.update(id, request));
	}

	@DeleteMapping("/boost-options/{id:\\d+}")
	public ResponseEntity<Void> deleteBoostOption(@PathVariable Long id) {
		boostOptionService.delete(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/options")
	public ResponseEntity<List<AppOptionDto>> options() {
		return ResponseEntity.ok(appOptionService.listAll());
	}

	@PostMapping("/options")
	public ResponseEntity<AppOptionDto> createOption(@Valid @RequestBody AppOptionRequest request) {
		return ResponseEntity.ok(appOptionService.create(request));
	}

	@PutMapping("/options/{id:\\d+}")
	public ResponseEntity<AppOptionDto> updateOption(@PathVariable Long id,
			@Valid @RequestBody AppOptionRequest request) {
		return ResponseEntity.ok(appOptionService.update(id, request));
	}

	@DeleteMapping("/options/{id:\\d+}")
	public ResponseEntity<Void> deleteOption(@PathVariable Long id) {
		appOptionService.delete(id);
		return ResponseEntity.noContent().build();
	}
}