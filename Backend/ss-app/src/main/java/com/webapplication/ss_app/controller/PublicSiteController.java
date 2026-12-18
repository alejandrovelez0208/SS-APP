package com.webapplication.ss_app.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.AppOptionDto;
import com.webapplication.ss_app.dtos.response.LegalDocumentDto;
import com.webapplication.ss_app.dtos.response.PublicSiteConfigDto;
import com.webapplication.ss_app.service.impl.AppOptionService;
import com.webapplication.ss_app.service.impl.LegalDocumentService;
import com.webapplication.ss_app.service.impl.SiteConfigService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Publico - Sitio", description = "Configuracion, contenido legal y opciones publicas")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicSiteController {

	private final SiteConfigService siteConfigService;

	private final LegalDocumentService legalDocumentService;

	private final AppOptionService appOptionService;

	@GetMapping("/site-config")
	public ResponseEntity<PublicSiteConfigDto> siteConfig() {
		return ResponseEntity.ok(siteConfigService.getPublicConfig());
	}

	@GetMapping("/legal/{slug}")
	public ResponseEntity<LegalDocumentDto> legal(@PathVariable String slug) {
		return ResponseEntity.ok(legalDocumentService.getActive(slug));
	}

	@GetMapping("/options")
	public ResponseEntity<Map<String, List<AppOptionDto>>> options() {
		return ResponseEntity.ok(appOptionService.getGroupedActive());
	}
}