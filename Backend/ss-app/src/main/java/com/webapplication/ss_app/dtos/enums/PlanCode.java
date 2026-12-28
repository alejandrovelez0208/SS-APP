package com.webapplication.ss_app.dtos.enums;

import java.util.Locale;

public enum PlanCode {

	INDEPENDENT_START,
	INDEPENDENT_PRO,
	AGENCY_3,
	AGENCY_8;

	public boolean supports(AccountType accountType) {
		return switch (this) {
			case INDEPENDENT_START, INDEPENDENT_PRO -> accountType == AccountType.INDEPENDENT;
			case AGENCY_3, AGENCY_8 -> accountType == AccountType.AGENCY;
		};
	}

	/**
	 * Resuelve el plan a partir del codigo de tabla (FREE/PRO/AGENCY_3/AGENCY_8)
	 * o del nombre del enum, sin lanzar excepciones.
	 */
	public static PlanCode fromCode(String raw) {
		if (raw == null) {
			return null;
		}
		return switch (raw.trim().toUpperCase(Locale.ROOT)) {
			case "FREE", "INDEPENDENT_START" -> INDEPENDENT_START;
			case "PRO", "INDEPENDENT_PRO" -> INDEPENDENT_PRO;
			case "AGENCY_3" -> AGENCY_3;
			case "AGENCY_8" -> AGENCY_8;
			default -> null;
		};
	}
}