package com.webapplication.ss_app.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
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
import com.webapplication.ss_app.service.interfaz.ReportService;
import com.webapplication.ss_app.service.impl.PublicAdService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping({"/api/public/listings", "/api/public/ads"})
@RequiredArgsConstructor
public class PublicAdController {

	private final PublicAdService publicAdService;

	private final ReportService reportService;

	@GetMapping
	public ResponseEntity<PublicProfilePageDto> search(@RequestParam(required = false) String search,
			@RequestParam(required = false) String city, @RequestParam(required = false) String zone,
			@RequestParam(required = false) Gender gender, @RequestParam(required = false) Long serviceId,
			@RequestParam(required = false) Long modalityId,
			@RequestParam(required = false, defaultValue = "false") boolean availableNow,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
		return ResponseEntity.ok(publicAdService.search(search, city, zone, gender, serviceId, modalityId,
				availableNow, page, size));
	}

	@GetMapping("/slug/{slug}")
	public ResponseEntity<PublicProfileDetailDto> getBySlug(@PathVariable String slug) {
		return ResponseEntity.ok(publicAdService.getBySlug(slug));
	}

	@GetMapping("/by-profile/{profileId:\\d+}")
	public ResponseEntity<PublicProfileDetailDto> getByProfile(@PathVariable Long profileId) {
		return ResponseEntity.ok(publicAdService.getCanonicalByProfileId(profileId));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<PublicProfileDetailDto> getById(@PathVariable Long id) {
		return ResponseEntity.ok(publicAdService.getById(id));
	}

	@PostMapping("/{id:\\d+}/gallery-view")
	public ResponseEntity<Void> galleryView(@PathVariable Long id, HttpServletRequest request,
			Authentication authentication) {
		publicAdService.recordGalleryOpen(id, clientIp(request), request.getHeader("User-Agent"),
				viewerEmail(authentication));
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id:\\d+}/report")
	public ResponseEntity<ProfileReportDto> report(@PathVariable Long id,
			@Valid @RequestBody ProfileReportRequest request, HttpServletRequest httpRequest) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(reportService.createForAd(id, request, clientIp(httpRequest)));
	}

	@PostMapping("/{id:\\d+}/view")
	public ResponseEntity<Void> view(@PathVariable Long id, HttpServletRequest request,
			Authentication authentication) {
		publicAdService.recordView(id, clientIp(request), request.getHeader("User-Agent"),
				viewerEmail(authentication));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{id:\\d+}/contact")
	public ResponseEntity<Void> contact(@PathVariable Long id,
			@RequestParam(required = false) String channel, HttpServletRequest request,
			Authentication authentication) {
		String target = publicAdService.recordContact(id, clientIp(request),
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
