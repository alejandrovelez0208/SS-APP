package com.webapplication.ss_app.util;

import com.webapplication.ss_app.entity.Profile;

/**
 * Criterio unico de perfil completo. Lo comparten la respuesta de sesion, el
 * readiness, el panel y el admin para evitar estados contradictorios.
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
				&& profile.getAge() != null
				&& profile.getHeightCm() != null
				&& profile.getWeightKg() != null
				&& profile.getOrientation() != null
				&& hasText(profile.getCountry())
				&& hasText(profile.getCity())
				&& hasText(profile.getPhoneNumber())
				&& profile.getBasicRate() != null
				&& profile.getServices() != null && !profile.getServices().isEmpty()
				&& profile.getChannels() != null && !profile.getChannels().isEmpty();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
