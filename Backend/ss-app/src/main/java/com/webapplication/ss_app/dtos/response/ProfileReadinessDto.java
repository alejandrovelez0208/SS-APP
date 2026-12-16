package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfileReadinessDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean visible;
	private boolean zoneVisible;
	private int completeness;
	private Long adId;
	private List<String> blockers;
	private List<String> recommendations;
	private List<Step> steps;

	@Data
	@Builder
	public static class Step implements Serializable {

		private static final long serialVersionUID = 1L;

		private String code;
		private boolean done;
		private boolean required;
	}
}
