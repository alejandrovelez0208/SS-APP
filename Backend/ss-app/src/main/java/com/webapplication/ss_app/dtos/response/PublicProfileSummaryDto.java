package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.math.BigDecimal;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicProfileSummaryDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long adId;
	private String profileName;
	private String adTitle;
	private String slug;
	private String zoneSlug;
	private String verificationLevel;
	private String headline;
	private Integer age;
	private String city;
	private String country;
	private String coverUrl;
	private BigDecimal basicRate;
	private String currency;
	private boolean verified;
	private boolean availableNow;
	private boolean featured;
	private boolean newAd;
	private boolean coverPhotosVerified;
	private java.util.List<String> services;
}
