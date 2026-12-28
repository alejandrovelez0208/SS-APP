package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;

import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.request.ProfileReportRequest;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;
import com.webapplication.ss_app.service.interfaz.ReportService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Público - Perfiles", description = "Listado y detalle público de perfiles")
@RestController
@RequestMapping("/api/public/profiles")
@RequiredArgsConstructor
public class PublicProfileController {

	private final PublicProfileService publicProfileService;

	private final ReportService reportService;

	@GetMapping
	public ResponseEntity<PublicProfilePageDto> search(@RequestParam(required = false) String search,
			@RequestParam(required = false) String city, @RequestParam(required = false) String zone,
			@RequestParam(required = false) Gender gender, @RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) Long modalityId,
			@RequestParam(required = false, defaultValue = "false") boolean availableNow,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
		return ResponseEntity.ok(publicProfileService.search(search, city, zone, gender, serviceId, modalityId,
				availableNow, page, size));
	}

	@PostMapping("/{id:\\d+}/available-now")
	public ResponseEntity<com.webapplication.ss_app.dtos.response.AvailableNowDto> activateAvailableNow(
			Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(publicProfileService.setAvailableNow(authentication.getName(), id, true));
	}

	@DeleteMapping("/{id:\\d+}/available-now")
	public ResponseEntity<com.webapplication.ss_app.dtos.response.AvailableNowDto> deactivateAvailableNow(
			Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(publicProfileService.setAvailableNow(authentication.getName(), id, false));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<PublicProfileDetailDto> getById(@PathVariable Long id) {
		return ResponseEntity.ok(publicProfileService.getById(id));
	}

	@GetMapping("/slug/{slug}")
	public ResponseEntity<PublicProfileDetailDto> getBySlug(@PathVariable String slug) {
		return ResponseEntity.ok(publicProfileService.getBySlug(slug));
	}

	@PostMapping("/{id:\\d+}/report")
	public ResponseEntity<ProfileReportDto> report(@PathVariable Long id,
			@Valid @RequestBody ProfileReportRequest request, HttpServletRequest httpRequest) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(reportService.createForProfile(id, request, clientIp(httpRequest)));
	}

	@PostMapping("/{id:\\d+}/view")
	public ResponseEntity<Void> view(@PathVariable Long id, HttpServletRequest request,
			Authentication authentication) {
		publicProfileService.recordView(id, clientIp(request), request.getHeader("User-Agent"),
				viewerEmail(authentication));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{id:\\d+}/contact")
	public ResponseEntity<Void> contact(@PathVariable Long id,
			@RequestParam(required = false) String channel, HttpServletRequest request,
			Authentication authentication) {
		String target = publicProfileService.recordContact(id, clientIp(request),
				request.getHeader("User-Agent"), channel, viewerEmail(authentication));
		return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
	}

	private String viewerEmail(Authentication authentication) {
		return authentication == null ? null : authentication.getName();
	}

	private String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
