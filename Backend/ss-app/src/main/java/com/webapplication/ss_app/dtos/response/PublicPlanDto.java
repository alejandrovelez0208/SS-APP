package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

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
}
