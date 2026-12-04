package com.webapplication.ss_app.security;

import java.util.regex.Pattern;

import com.webapplication.ss_app.exception.BusinessRuleException;

public final class PasswordPolicy {

	private static final int MIN_LENGTH = 8;

	private static final Pattern LETTER = Pattern.compile("[A-Za-z]");

	private static final Pattern DIGIT = Pattern.compile("\\d");

	private PasswordPolicy() {
	}

	public static void validate(String password) {
		if (password == null || password.length() < MIN_LENGTH) {
			throw new BusinessRuleException("Password must be at least 8 characters long");
		}
		if (!LETTER.matcher(password).find() || !DIGIT.matcher(password).find()) {
			throw new BusinessRuleException("Password must contain at least one letter and one number");
		}
	}
}
