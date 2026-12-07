package com.webapplication.ss_app.dtos.enums;

/**
 * Documentos aceptados para verificar identidad y mayoría de edad.
 *
 * <p>
 * La licencia de conducir queda fuera a propósito: no acredita edad con la
 * misma fiabilidad y facilita suplantaciones.
 */
public enum IdentityDocumentType {

	CEDULA_CIUDADANIA("Cédula de ciudadanía"), CEDULA_EXTRANJERIA("Cédula de extranjería"),
	PASAPORTE("Pasaporte");

	private final String displayName;

	IdentityDocumentType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
