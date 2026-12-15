package com.webapplication.ss_app.dtos.enums;

/**
 * Nivel de verificación de un perfil.
 *
 * <ul>
 * <li>{@code NONE}: sin verificar, no puede publicarse.</li>
 * <li>{@code AGE_VERIFIED}: mayoría de edad comprobada.</li>
 * <li>{@code IDENTITY_VERIFIED}: documento y rostro comprobados.</li>
 * </ul>
 */
public enum ProfileVerificationLevel {

	NONE("None"), AGE_VERIFIED("Age verified"), IDENTITY_VERIFIED("Identity verified");

	private final String displayName;

	ProfileVerificationLevel(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean canPublish() {
		return this != NONE;
	}
}
