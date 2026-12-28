package com.webapplication.ss_app.dtos.response;

import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DiditBalanceDto {
	private Integer balanceChecks;
	private String creditExpiresAt;
	private int lowBalanceThreshold;
	private boolean lowBalance;
	private boolean creditExpiringSoon;
	private String lastFailureAt;
	private String lastFailureMessage;
	private Instant updatedAt;
}
