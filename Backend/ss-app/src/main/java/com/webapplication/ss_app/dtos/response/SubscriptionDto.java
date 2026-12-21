package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SubscriptionDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private PlanCode planCode;
	private String planName;
	private SubscriptionStatus status;
	private long monthlyPriceCop;
	private int maxProfiles;
	private int includedBoosts;
	private boolean analytics;
	private Instant startsAt;
	private Instant endsAt;
}
