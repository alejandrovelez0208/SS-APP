package com.webapplication.ss_app.dtos.enums;

public enum PlanCode {

	INDEPENDENT_START("Independent Start", 39_000, 1, 0),
	INDEPENDENT_PRO("Independent Pro", 69_000, 1, 2),
	AGENCY_3("Agency 3", 129_000, 3, 0),
	AGENCY_8("Agency 8", 229_000, 8, 4);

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
