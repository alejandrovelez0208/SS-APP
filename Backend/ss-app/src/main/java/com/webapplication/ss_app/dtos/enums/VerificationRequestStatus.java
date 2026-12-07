package com.webapplication.ss_app.dtos.enums;

/**
 * Estado de una solicitud de verificación de identidad.
 *
 * <p>
 * Nunca se aprueba por tiempo: una solicitud vencida pasa a {@code EXPIRED} y
 * debe reenviarse o escalarse.
 */
public enum VerificationRequestStatus {

	PENDING("Pending"), APPROVED("Approved"), REJECTED("Rejected"), EXPIRED("Expired"), CANCELLED("Cancelled");

	private final String displayName;

	VerificationRequestStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean isFinal() {
		return this != PENDING;
	}
}
