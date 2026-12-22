package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicPlanDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String code;
	private String name;
	private long priceCop;
	private int maxProfiles;
	private int includedBoosts;
	private int maxPhotos;
	private boolean analytics;
	private String features;
	private List<String> benefits;
	private boolean featured;
	private String ctaLabel;
	private String ctaRoute;
	private boolean active;
	private String audience;
}