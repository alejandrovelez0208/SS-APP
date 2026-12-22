package com.webapplication.ss_app.controller;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.request.AdRequest;
import com.webapplication.ss_app.dtos.response.AdPhotoCandidateDto;
import com.webapplication.ss_app.dtos.response.AdResponseDto;
import com.webapplication.ss_app.dtos.response.PanelAdListDto;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.ShareAssetsDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.impl.AdService;
import com.webapplication.ss_app.service.impl.PublicAdService;
import com.webapplication.ss_app.service.impl.SiteConfigService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;
import com.webapplication.ss_app.util.Slugs;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Panel - Anuncios", description = "Mis anuncios: multiples anuncios por perfil")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping({"/api/panel/listings", "/api/panel/ads"})
@RequiredArgsConstructor
public class PanelAdController {

	private final AdService adService;

	private final PublicAdService publicAdService;

	private final UserRepository userRepository;

	private final SubscriptionService subscriptionService;

	private final AdRepository adRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final SiteConfigService siteConfigService;

	@Value("${app.public.url:${app.frontend.url:http://localhost:4200}}")
	private String publicUrl;

	@Value("${app.ads.max-drafts-per-account:10}")
	private int maxDraftsPerAccount;

	@GetMapping
	public ResponseEntity<PanelAdListDto> list(Authentication authentication) {
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		Long accountId = user.getAccount().getIdAccount();
		SubscriptionDto subscription = subscriptionService.getForAccount(user.getAccount());
		int activeLimit = subscription.getMaxProfiles();
		long activeCount = adRepository.countByProfile_Account_IdAccountAndStatus(accountId, AdStatus.ACTIVE);
		long draftCount = adRepository.countByProfile_Account_IdAccountAndStatus(accountId, AdStatus.DRAFT);
		boolean canCreate = draftCount < maxDraftsPerAccount;
		boolean analyticsEnabled = subscription.isAnalytics();
		Instant since = Instant.now().minus(30, ChronoUnit.DAYS);
		List<PanelAdListDto.AdListItemDto> ads = adService.listForAccount(authentication.getName()).stream()
				.map(ad -> PanelAdListDto.AdListItemDto.builder()
						.ad(ad)
						.viewsLast30Days(analyticsEnabled
								? contactEventRepository.countByAdIdAndEventTypeAndOccurredAtAfter(
										ad.getId(), "VIEW", since)
								: 0)
						.contactClicksLast30Days(analyticsEnabled
								? contactEventRepository.countByAdIdAndEventTypeAndOccurredAtAfter(
										ad.getId(), "CONTACT_CLICK", since)
								: 0)
						.build())
				.toList();
		return ResponseEntity.ok(PanelAdListDto.builder()
				.planName(subscription.getPlanName())
				.activeLimit(activeLimit)
				.activeCount(activeCount)
				.draftLimit(maxDraftsPerAccount)
				.draftCount(draftCount)
				.canCreate(canCreate)
				.createBlockedReason(canCreate ? null
						: "Máximo " + maxDraftsPerAccount + " borradores por cuenta")
				.analyticsEnabled(analyticsEnabled)
				.ads(ads)
				.build());
	}

	@PostMapping
	public ResponseEntity<AdResponseDto> create(Authentication authentication,
			@Valid @RequestBody AdRequest request) {
		Long profileId = resolveProfileId(authentication.getName(), request.getProfileId());
		return ResponseEntity.ok(adService.createDraft(authentication.getName(), profileId, request));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<AdResponseDto> get(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(adService.getForAccount(authentication.getName(), id));
	}

	@PutMapping("/{id:\\d+}")
	public ResponseEntity<AdResponseDto> update(Authentication authentication, @PathVariable Long id,
			@Valid @RequestBody AdRequest request) {
		return ResponseEntity.ok(adService.update(authentication.getName(), id, request));
	}

	@PostMapping("/{id:\\d+}/publish")
	public ResponseEntity<AdResponseDto> publish(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(adService.publish(authentication.getName(), id));
	}

	@PostMapping("/{id:\\d+}/pause")
	public ResponseEntity<AdResponseDto> pause(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(adService.pause(authentication.getName(), id));
	}

	@PostMapping("/{id:\\d+}/resume")
	public ResponseEntity<AdResponseDto> resume(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(adService.resume(authentication.getName(), id));
	}

	@PostMapping("/{id:\\d+}/duplicate")
	public ResponseEntity<AdResponseDto> duplicate(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(adService.duplicate(authentication.getName(), id));
	}

	@DeleteMapping("/{id:\\d+}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable Long id) {
		adService.delete(authentication.getName(), id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id:\\d+}/refresh-from-profile")
	public ResponseEntity<AdResponseDto> refreshFromProfile(Authentication authentication,
			@PathVariable Long id) {
		return ResponseEntity.ok(adService.refreshFromProfile(authentication.getName(), id));
	}

	@GetMapping("/{id:\\d+}/preview")
	public ResponseEntity<PublicProfileDetailDto> preview(Authentication authentication, @PathVariable Long id) {
		return ResponseEntity.ok(publicAdService.getPreview(authentication.getName(), id));
	}

	@GetMapping("/{id:\\d+}/photos-candidates")
	public ResponseEntity<List<AdPhotoCandidateDto>> photoCandidates(Authentication authentication,
			@PathVariable Long id) {
		return ResponseEntity.ok(adService.photoCandidates(authentication.getName(), id));
	}

	@GetMapping("/{id:\\d+}/share-assets")
	public ResponseEntity<ShareAssetsDto> shareAssets(Authentication authentication, @PathVariable Long id) {
		AdResponseDto ad = adService.getForAccount(authentication.getName(), id);
		String citySlug = ad.getCity() == null ? null : Slugs.slugify(ad.getCity());
		String path = citySlug != null && ad.getZoneSlug() != null ? "/" + citySlug + "/" + ad.getZoneSlug()
				+ "/" + ad.getSlug() : "/profiles/" + ad.getProfileId();
		String base = publicUrl == null ? "" : publicUrl.replaceAll("/+$", "");
		String url = base + path;
		String safeTitle = ad.getTitle().replace("&", "&amp;").replace("\"", "&quot;")
				.replace("<", "&lt;").replace(">", "&gt;");
		String embedHtml = "<a href=\"" + url + "\" target=\"_blank\" rel=\"noopener\" "
				+ "style=\"display:inline-flex;align-items:center;gap:6px;padding:6px 12px;"
				+ "border:1px solid #e0c27f;border-radius:999px;background:#121212;color:#e0c27f;"
				+ "font-family:sans-serif;font-size:13px;text-decoration:none\">&#10003; " + safeTitle
				+ " - perfil verificado en " + siteConfigService.valueOr("brand_name", "") + "</a>";
		return ResponseEntity.ok(ShareAssetsDto.builder().url(url).path(path).embedHtml(embedHtml).build());
	}

	private Long resolveProfileId(String email, Long requestedProfileId) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		List<Profile> profiles = user.getAccount().getProfiles();
		if (requestedProfileId != null) {
			return requestedProfileId;
		}
		if (profiles == null || profiles.isEmpty()) {
			throw new ResourceNotFoundException("Profile not found");
		}
		return profiles.get(0).getId();
	}
}
