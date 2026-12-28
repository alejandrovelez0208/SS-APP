package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FunnelOverviewDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<FunnelStepDto> steps;
	private long signupStarted;
	private long profilePublished;
	private double signupToPublishedRate;
	private boolean alert;
	private double alertThreshold;
	private Integer periodDays;
	private String accountType;
	private String zone;
	private Instant generatedAt;

	@Data
	@Builder
	public static class FunnelStepDto implements Serializable {

		private static final long serialVersionUID = 1L;

		private String event;
		private long accounts;
		private Double conversionFromPrevious;
	}
}
