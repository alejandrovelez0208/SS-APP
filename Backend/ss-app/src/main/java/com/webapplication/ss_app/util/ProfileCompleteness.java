package com.webapplication.ss_app.util;

import com.webapplication.ss_app.entity.Profile;

/**
 * Criterio unico de perfil completo (datos de la persona). El anuncio tiene su
 * propia completitud en {@link AdCompleteness}.
 */
public final class ProfileCompleteness {

	private ProfileCompleteness() {
	}

	public static boolean isComplete(Profile profile) {
		if (profile == null) {
			return false;
		}
		return hasText(profile.getProfileName())
				&& profile.getGender() != null
				&& profile.getBirthDate() != null
				&& AgeCalculator.isAdult(profile.getBirthDate())
				&& profile.getHeightCm() != null
				&& profile.getWeightKg() != null
				&& profile.getOrientation() != null
				&& hasText(profile.getCountry())
				&& hasText(profile.getPhoneNumber())
				&& profile.getChannels() != null && !profile.getChannels().isEmpty();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
