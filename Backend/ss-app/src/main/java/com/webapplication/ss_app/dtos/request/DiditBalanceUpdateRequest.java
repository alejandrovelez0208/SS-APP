package com.webapplication.ss_app.dtos.request;

import lombok.Data;

@Data
public class DiditBalanceUpdateRequest {
	private Integer balanceChecks;
	private String creditExpiresAt;
}
