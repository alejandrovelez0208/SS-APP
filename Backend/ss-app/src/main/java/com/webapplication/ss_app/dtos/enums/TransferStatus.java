package com.webapplication.ss_app.dtos.enums;

/**
 * Estado de una solicitud de transferencia de perfil entre cuentas.
 */
public enum TransferStatus {

	PENDING("Pending"), APPROVED("Approved"), REJECTED("Rejected"), ESCALATED("Escalated");

	private final String displayName;

	TransferStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean isOpen() {
		return this == PENDING || this == ESCALATED;
	}
}
