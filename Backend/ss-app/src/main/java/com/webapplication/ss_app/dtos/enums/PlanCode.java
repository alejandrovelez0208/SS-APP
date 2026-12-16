package com.webapplication.ss_app.dtos.enums;

public enum PlanCode {

	INDEPENDENT_START("Free", 0, 3, 0),
	INDEPENDENT_PRO("Pro", 69_000, 3, 2),
	AGENCY_3("Agency 3", 149_000, 6, 4),
	AGENCY_8("Agency 8", 299_000, 12, 12);

	private final String displayName;
	private final long monthlyPriceCop;
	private final int maxProfiles;
	private final int includedBoosts;

	PlanCode(String displayName, long monthlyPriceCop, int maxProfiles, int includedBoosts) {
		this.displayName = displayName;
		this.monthlyPriceCop = monthlyPriceCop;
		this.maxProfiles = maxProfiles;
		this.includedBoosts = includedBoosts;
	}

	public String getDisplayName() {
		return displayName;
	}

	public long getMonthlyPriceCop() {
		return monthlyPriceCop;
	}

	public int getMaxProfiles() {
		return maxProfiles;
	}

	public int getIncludedBoosts() {
		return includedBoosts;
	}

	public boolean supports(AccountType accountType) {
		return switch (this) {
			case INDEPENDENT_START, INDEPENDENT_PRO -> accountType == AccountType.INDEPENDENT;
			case AGENCY_3, AGENCY_8 -> accountType == AccountType.AGENCY;
		};
	}
}
