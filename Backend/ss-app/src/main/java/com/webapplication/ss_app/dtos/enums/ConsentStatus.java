package com.webapplication.ss_app.dtos.enums;

/**
 * Autorización de una persona para aparecer en un perfil.
 */
public enum ConsentStatus {

	PENDING("Pending"), ACCEPTED("Accepted"), REVOKED("Revoked");

	private final String displayName;

	ConsentStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
