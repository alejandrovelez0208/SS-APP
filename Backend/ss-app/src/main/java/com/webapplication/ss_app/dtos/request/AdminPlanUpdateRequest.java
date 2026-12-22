package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import lombok.Data;

@Data
public class AdminPlanUpdateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private String name;
	private Long priceCop;
	private Integer maxProfiles;
	private Integer includedBoosts;
	private Integer maxPhotos;
	private Boolean analytics;
	private Boolean active;
	private String audience;
	private String features;
	private Boolean featured;
	private String ctaLabel;
	private String ctaRoute;
}