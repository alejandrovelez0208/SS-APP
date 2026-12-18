package com.webapplication.ss_app.dtos.enums;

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
}