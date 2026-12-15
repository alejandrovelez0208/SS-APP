package com.webapplication.ss_app.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Slugs {

	private Slugs() {
	}

	public static String slugify(String value) {
		if (value == null) {
			return "";
		}
		String normalized = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return normalized.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
	}

	public static String profileSlug(String profileName, Long id) {
		String base = slugify(profileName);
		if (base.isBlank()) {
			base = "profile";
		}
		if (base.length() > 140) {
			base = base.substring(0, 140);
		}
		return base + "-" + id;
	}
}
