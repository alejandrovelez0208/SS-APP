package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

@Tag(name = "P?blico - Perfiles", description = "Listado y detalle p?blico de perfiles")
@RestController
@RequestMapping("/api/public/profiles")
@RequiredArgsConstructor
public class PublicProfileController {

	private final PublicProfileService publicProfileService;

	@GetMapping
	public ResponseEntity<PublicProfilePageDto> search(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) String city,
			@RequestParam(required = false) Gender gender,
			@RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) Long modalityId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "12") int size) {
		return ResponseEntity.ok(publicProfileService.search(search, city, gender, serviceId, modalityId,
				page, size));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<PublicProfileDetailDto> getById(@PathVariable Long id) {
		return ResponseEntity.ok(publicProfileService.getById(id));
	}
}
