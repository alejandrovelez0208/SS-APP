package com.webapplication.ss_app.util;

import java.util.List;
import java.util.Locale;

import com.webapplication.ss_app.exception.BusinessRuleException;

/**
 * Validación básica de contenido para evitar spam evidente.
 * No sustituye una moderación humana.
 */
public final class TextModeration {

	private static final List<String> BLOCKED_WORDS = List.of("puta", "perra", "estafa", "scam", "casino",
			"viagra");

	private static final List<String> BLOCKED_PATTERNS = List.of("http://", "https://", "www.", "<script");

	private TextModeration() {
	}

	public static void validateProfileText(String profileName, String headline, String aboutShort, String aboutLong) {
		validate("Profile name", profileName);
		validate("Headline", headline);
		validate("About", aboutShort);
		validate("About", aboutLong);
	}

	public static void validate(String field, String value) {
		if (value == null || value.isBlank()) {
			return;
		}

		String normalized = value.toLowerCase(Locale.ROOT);

		for (String pattern : BLOCKED_PATTERNS) {
			if (normalized.contains(pattern)) {
				throw new BusinessRuleException(field + " contains a link or invalid content");
			}
		}

		for (String word : BLOCKED_WORDS) {
			if (normalized.contains(word)) {
				throw new BusinessRuleException(field + " contains blocked language");
			}
		}
	}
}
