package com.webapplication.ss_app.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileResponse;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.service.interfaz.ProfileService;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Anuncio", description = "Mi anuncio: borrador, publicar, pausar y reanudar")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/panel/ads")
@RequiredArgsConstructor
public class PanelAdController {

	private final ProfileService profileService;

	private final PublicProfileService publicProfileService;

	@Value("${app.public.url:${app.frontend.url:http://localhost:4200}}")
	private String publicUrl;

	@GetMapping("/{profileId:\\d+}")
	public ResponseEntity<ProfileResponse> get(Authentication authentication, @PathVariable Long profileId) {
		return ResponseEntity.ok(profileService.getOwnedProfile(authentication.getName(), profileId));
	}

	@PutMapping("/{profileId:\\d+}")
	public ResponseEntity<ProfileResponse> update(Authentication authentication, @PathVariable Long profileId,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(profileService.updateProfile(authentication.getName(), profileId, request));
	}

	@PostMapping("/{profileId:\\d+}/publish")
	public ResponseEntity<ProfileResponse> publish(Authentication authentication, @PathVariable Long profileId) {
		return ResponseEntity.ok(
				profileService.updateProfileStatus(authentication.getName(), profileId, ProfileStatus.ACTIVE));
	}

	@PostMapping("/{profileId:\\d+}/pause")
	public ResponseEntity<ProfileResponse> pause(Authentication authentication, @PathVariable Long profileId) {
		return ResponseEntity.ok(
				profileService.updateProfileStatus(authentication.getName(), profileId, ProfileStatus.PAUSED));
	}

	@PostMapping("/{profileId:\\d+}/resume")
	public ResponseEntity<ProfileResponse> resume(Authentication authentication, @PathVariable Long profileId) {
		return ResponseEntity.ok(
				profileService.updateProfileStatus(authentication.getName(), profileId, ProfileStatus.ACTIVE));
	}

	@GetMapping("/{profileId:\\d+}/preview")
	public ResponseEntity<PublicProfileDetailDto> preview(Authentication authentication,
			@PathVariable Long profileId) {
		return ResponseEntity.ok(publicProfileService.getPreview(authentication.getName(), profileId));
	}

	@GetMapping("/{profileId:\\d+}/share-assets")
	public ResponseEntity<com.webapplication.ss_app.dtos.response.ShareAssetsDto> shareAssets(
			Authentication authentication, @PathVariable Long profileId) {
		ProfileResponse profile = profileService.getOwnedProfile(authentication.getName(), profileId);
		String slug = profile.getAdSlug() != null && !profile.getAdSlug().isBlank()
				? profile.getAdSlug()
				: profile.getSlug();
		String path;
		if (slug != null && profile.getZoneSlug() != null && profile.getCity() != null) {
			path = "/" + com.webapplication.ss_app.util.Slugs.slugify(profile.getCity()) + "/"
					+ profile.getZoneSlug() + "/" + slug;
		} else {
			path = "/profiles/" + profile.getId();
		}
		String base = publicUrl == null ? "" : publicUrl.replaceAll("/+$", "");
		String url = base + path;
		String title = profile.getAdTitle() != null && !profile.getAdTitle().isBlank()
				? profile.getAdTitle()
				: profile.getProfileName();
		String safeTitle = title.replace("&", "&amp;").replace("\"", "&quot;")
				.replace("<", "&lt;").replace(">", "&gt;");
		String embedHtml = "<a href=\"" + url + "\" target=\"_blank\" rel=\"noopener\" "
				+ "style=\"display:inline-flex;align-items:center;gap:6px;padding:6px 12px;"
				+ "border:1px solid #e0c27f;border-radius:999px;background:#121212;color:#e0c27f;"
				+ "font-family:sans-serif;font-size:13px;text-decoration:none\">"
				+ "&#10003; " + safeTitle + " - perfil verificado en SweetScort</a>";
		return ResponseEntity.ok(com.webapplication.ss_app.dtos.response.ShareAssetsDto.builder()
				.path(path)
				.url(url)
				.embedHtml(embedHtml)
				.build());
	}
}
