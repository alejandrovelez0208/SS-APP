package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.request.CatalogCreateRequest;
import com.webapplication.ss_app.dtos.request.CatalogStatusRequest;
import com.webapplication.ss_app.dtos.response.CatalogResponse;
import com.webapplication.ss_app.dtos.response.MessageResponse;
import com.webapplication.ss_app.service.interfaz.CatalogService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Tag(name = "Cat?logos", description = "Cat?logos compartidos (servicios, modalidades, canales, etc.)")
@RestController
@RequestMapping("/api/catalogs")
@RequiredArgsConstructor
public class CatalogController {

	private final CatalogService catalogService;

	@GetMapping
	public ResponseEntity<List<CatalogResponse>> getAll(@RequestParam(required = false) CatalogType type,
			@RequestParam(required = false) Boolean active) {
		return ResponseEntity.ok(catalogService.getAllCatalogs(type, active));
	}

	@GetMapping("/types")
	public ResponseEntity<List<Map<String, String>>> getTypes() {
		return ResponseEntity.ok(Arrays.stream(CatalogType.values())
				.map(type -> Map.of("value", type.name(), "label", type.getLabel()))
				.toList());
	}

	@GetMapping("/page")
	public ResponseEntity<Page<CatalogResponse>> getPage(@RequestParam(required = false) CatalogType type,
			@RequestParam(required = false) Boolean active, @RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(catalogService.getCatalogsPage(type, active, search, page, size));
	}

	@PostMapping
	public ResponseEntity<CatalogResponse> create(@Valid @RequestBody CatalogCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCatalog(request));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<CatalogResponse> updateStatus(@PathVariable Long id,
			@Valid @RequestBody CatalogStatusRequest request) {
		return ResponseEntity.ok(catalogService.updateStatus(id, request.getActive()));
	}

	@DeleteMapping("/{id}/delete")
	public ResponseEntity<MessageResponse> deleteItem(@PathVariable Long id) {
		return ResponseEntity.ok(catalogService.deleteItem(id));
	}
}
