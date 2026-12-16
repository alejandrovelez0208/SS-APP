package com.webapplication.ss_app.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.ProfileReadinessDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.util.AdCompleteness;
import com.webapplication.ss_app.util.ProfileCompleteness;

import lombok.RequiredArgsConstructor;

/**
 * Explica al usuario por que su anuncio no es visible y que le falta para
 * publicarlo. La completitud se calcula sobre el anuncio, no sobre los campos
 * legados del perfil.
 */
@Service
@RequiredArgsConstructor
public class ProfileReadinessService {

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final AdRepository adRepository;

	@Transactional(readOnly = true)
	public ProfileReadinessDto getReadiness(String email, Long profileId) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

		Profile profile = (profileId == null
				? profileRepository.findFirstByAccount_IdAccount(user.getAccount().getIdAccount())
				: profileRepository.findByIdWithAccountAndPhotos(profileId))
						.orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

		if (profileId != null
				&& !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}

		boolean isAgency = user.getAccount().getType() == AccountType.AGENCY;
		boolean emailVerified = user.isEmailVerified();
		boolean complete = ProfileCompleteness.isComplete(profile);
		boolean ageVerified = profile.getVerificationLevel() != null
				&& profile.getVerificationLevel() != ProfileVerificationLevel.NONE;
		boolean identityVerified = profile.getVerificationLevel() == ProfileVerificationLevel.IDENTITY_VERIFIED;
		boolean accountOk = user.getAccount().getStatus() == AccountStatus.ACTIVE && user.isEnabled();

		List<Ad> ads = adRepository.findByProfile_IdOrderByUpdatedAtDesc(profile.getId());
		Ad ad = ads.isEmpty() ? null : ads.get(0);
		AdCompleteness.Result adCompletion = AdCompleteness.evaluate(ad);
		boolean adExists = ad != null;
		boolean title = ad != null && ad.getTitle() != null && !ad.getTitle().isBlank();
		boolean zone = ad != null && ad.getCity() != null && !ad.getCity().isBlank()
				&& ad.getZoneSlug() != null && !ad.getZoneSlug().isBlank();
		boolean coverApproved = ad != null && ad.getCoverPhoto() != null
				&& ad.getCoverPhoto().getModerationStatus() == ModerationStatus.APPROVED;
		boolean adActive = ad != null && ad.getStatus() == AdStatus.ACTIVE;

		List<ProfileReadinessDto.Step> steps = new ArrayList<>();
		steps.add(step("EMAIL", emailVerified, true));
		steps.add(step("AD_EXISTS", adExists, true));
		steps.add(step("TITLE", title, true));
		steps.add(step("ZONE", zone, true));
		steps.add(step("PHOTO_APPROVED", coverApproved, true));
		steps.add(step("AGE_VERIFIED", ageVerified, true));
		steps.add(step("AD_ACTIVE", adActive, true));
		steps.add(step("IDENTITY_VERIFIED", identityVerified, isAgency));
		steps.add(step("PROFILE_COMPLETE", complete, false));

		List<String> blockers = steps.stream()
				.filter(step -> step.isRequired() && !step.isDone())
				.map(ProfileReadinessDto.Step::getCode)
				.toList();

		boolean visible = blockers.isEmpty() && accountOk;
		boolean zoneVisible = visible && zone;

		List<String> recommendations = new ArrayList<>();
		for (AdCompleteness.Step step : adCompletion.steps()) {
			if (!step.done() && !"TITLE".equals(step.code()) && !"ZONE".equals(step.code())) {
				recommendations.add(step.code());
			}
		}
		if (!complete) {
			recommendations.add("PROFILE_COMPLETE");
		}

		return ProfileReadinessDto.builder()
				.visible(visible)
				.zoneVisible(zoneVisible)
				.completeness(adCompletion.percent())
				.adId(ad == null ? null : ad.getId())
				.blockers(blockers)
				.recommendations(recommendations)
				.steps(steps)
				.build();
	}

	private ProfileReadinessDto.Step step(String code, boolean done, boolean required) {
		return ProfileReadinessDto.Step.builder().code(code).done(done).required(required).build();
	}
}
