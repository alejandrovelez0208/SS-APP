package com.webapplication.ss_app.dtos.enums;

public enum MemberPreferenceType {

	MAN("Man"), WOMAN("Woman"), EVERYONE("Everyone");

	private final String displayName;

	MemberPreferenceType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
