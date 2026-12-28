package com.webapplication.ss_app.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.PublicProfileShowcaseDto;
import com.webapplication.ss_app.service.impl.PublicAdService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public/profiles")
@RequiredArgsConstructor
public class PublicProfileShowcaseController {

	private final PublicAdService publicAdService;

	@GetMapping("/{profileId:\\d+}/showcase")
	public ResponseEntity<PublicProfileShowcaseDto> showcase(@PathVariable Long profileId) {
		return ResponseEntity.ok(publicAdService.getProfileShowcase(profileId));
	}

	@PostMapping("/{profileId:\\d+}/showcase/gallery-view")
	public ResponseEntity<Void> galleryView(@PathVariable Long profileId, HttpServletRequest request,
			Authentication authentication) {
		publicAdService.recordProfileGalleryOpen(profileId, clientIp(request), request.getHeader("User-Agent"),
				viewerEmail(authentication));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{profileId:\\d+}/showcase/contact")
	public ResponseEntity<Void> contact(@PathVariable Long profileId,
			@RequestParam(required = false) String channel, HttpServletRequest request,
			Authentication authentication) {
		String target = publicAdService.recordProfileContact(profileId, clientIp(request),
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
