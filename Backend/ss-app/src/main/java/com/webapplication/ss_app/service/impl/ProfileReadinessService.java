package com.webapplication.ss_app.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.ProfileReadinessDto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.util.ProfileCompleteness;

import lombok.RequiredArgsConstructor;

/**
 * Explica al usuario por qué su perfil no es visible y qué le falta.
 */
@Service
@RequiredArgsConstructor
public class ProfileReadinessService {

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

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
		boolean zone = profile.getZoneSlug() != null && !profile.getZoneSlug().isBlank();
		boolean photoApproved = profile.getPhotos() != null && profile.getPhotos().stream()
				.anyMatch(photo -> photo.getModerationStatus() == ModerationStatus.APPROVED);
		boolean active = profile.getStatus() == ProfileStatus.ACTIVE;
		boolean accountOk = user.getAccount().getStatus() == AccountStatus.ACTIVE && user.isEnabled();

		List<ProfileReadinessDto.Step> steps = new ArrayList<>();
		steps.add(step("EMAIL", emailVerified, true));
		steps.add(step("PROFILE_COMPLETE", complete, false));
		steps.add(step("AGE_VERIFIED", ageVerified, true));
		steps.add(step("IDENTITY_VERIFIED", identityVerified, isAgency));
		steps.add(step("ZONE", zone, false));
		steps.add(step("PHOTO_APPROVED", photoApproved, true));
		steps.add(step("ACTIVE", active, true));

		List<String> blockers = steps.stream()
				.filter(step -> step.isRequired() && !step.isDone())
				.map(ProfileReadinessDto.Step::getCode)
				.toList();

		boolean visible = blockers.isEmpty() && accountOk;
		boolean zoneVisible = visible && zone;

		int photoCount = profile.getPhotos() == null ? 0 : profile.getPhotos().size();
		boolean hasAbout = (profile.getAboutShort() != null && !profile.getAboutShort().isBlank())
				|| (profile.getAboutLong() != null && !profile.getAboutLong().isBlank());
		boolean hasRate = profile.getBasicRate() != null;

		int completeness = 0;
		if (complete) {
			completeness += 30;
		}
		if (ageVerified) {
			completeness += 20;
		}
		if (photoApproved) {
			completeness += 15;
		}
		if (zone) {
			completeness += 10;
		}
		if (identityVerified) {
			completeness += 10;
		}
		if (photoCount >= 3) {
			completeness += 5;
		}
		if (hasRate) {
			completeness += 5;
		}
		if (hasAbout) {
			completeness += 5;
		}

		List<String> recommendations = new ArrayList<>();
		if (!complete) {
			recommendations.add("PROFILE_COMPLETE");
		}
		if (!zone) {
			recommendations.add("ZONE");
		}
		if (!identityVerified) {
			recommendations.add("IDENTITY_VERIFIED");
		}
		if (photoCount < 3) {
			recommendations.add("MORE_PHOTOS");
		}
		if (!hasRate) {
			recommendations.add("RATE");
		}
		if (!hasAbout) {
			recommendations.add("ABOUT");
		}

		return ProfileReadinessDto.builder()
				.visible(visible)
				.zoneVisible(zoneVisible)
				.completeness(completeness)
				.blockers(blockers)
				.recommendations(recommendations)
				.steps(steps)
				.build();
	}

	private ProfileReadinessDto.Step step(String code, boolean done, boolean required) {
		return ProfileReadinessDto.Step.builder().code(code).done(done).required(required).build();
	}
}
