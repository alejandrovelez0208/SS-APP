package com.webapplication.ss_app.dtos.enums;

/**
 * Piezas que componen una solicitud de verificación.
 */
public enum VerificationDocumentKind {

	DOCUMENT_FRONT("Document front"), DOCUMENT_BACK("Document back"), SELFIE("Selfie");

	private final String displayName;

	VerificationDocumentKind(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
