package com.webapplication.ss_app.dtos.enums;

/**
 * Alcance de una solicitud de verificación.
 *
 * <ul>
 * <li>{@code ACCOUNT}: identidad del responsable de la cuenta.</li>
 * <li>{@code PROFILE}: identidad de la persona que aparece en un perfil.</li>
 * </ul>
 */
public enum VerificationLevel {

	ACCOUNT("Account"), PROFILE("Profile");

	private final String displayName;

	VerificationLevel(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
