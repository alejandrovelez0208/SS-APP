package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel;
import com.webapplication.ss_app.dtos.response.AgeCheckResultDto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.util.ImageRules;

import lombok.RequiredArgsConstructor;

/**
 * Estimación de edad con una selfie. No guarda la imagen ni el resultado
 * biométrico: solo decide si pasa o se escala a documento.
 */
@Service
@RequiredArgsConstructor
public class AgeEstimationService {

	private final DiditClient diditClient;

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final FunnelService funnelService;

	private final SiteConfigService siteConfigService;

	@Value("${app.verification.age.pass-min:23}")
	private double passMin;

	@Transactional
	public AgeCheckResultDto check(String email, Long profileId, MultipartFile selfie) {
		ImageRules.validate(selfie);

		User user = userRepository.findByEmail(email).orElse(null);
		Long accountId = user != null && user.getAccount() != null ? user.getAccount().getIdAccount() : null;
		funnelService.record(FunnelService.AGE_CHECK_STARTED, accountId, profileId);

		double threshold = siteConfigService.doubleValue("verification_age_pass_min", passMin);
		DiditClient.AgeEstimation estimation = diditClient.estimateAge(selfie, threshold);
		boolean livenessOk = "Approved".equals(estimation.status());
		Double age = estimation.age();

		String result;
		if (age == null || !livenessOk) {
			result = "ESCALATE";
		} else if (age >= threshold) {
			result = "PASS";
		} else {
			result = "ESCALATE";
		}

		if ("PASS".equals(result) && profileId != null) {
			if (user == null) {
				throw new ResourceNotFoundException("User not found: " + email);
			}
			Profile profile = profileRepository.findById(profileId)
					.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

			if (user.getAccount() == null
					|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
				throw new ResourceNotFoundException("Profile not found: " + profileId);
			}
			if (profile.getVerificationLevel() == ProfileVerificationLevel.NONE) {
				profile.setVerificationLevel(ProfileVerificationLevel.AGE_VERIFIED);
				if (profile.getAgeVerifiedAt() == null) {
					profile.setAgeVerifiedAt(java.time.Instant.now());
				}
				profileRepository.save(profile);
			}
		}

		if ("PASS".equals(result)) {
			funnelService.recordOnce(FunnelService.AGE_CHECK_PASSED, accountId, profileId);
		} else {
			funnelService.record(FunnelService.AGE_CHECK_ESCALATED, accountId, profileId);
		}

		return AgeCheckResultDto.builder()
				.result(result)
				.age(age)
				.livenessScore(estimation.score())
				.providerStatus(estimation.status())
				.warnings(List.copyOf(estimation.warnings()))
				.build();
	}
}
