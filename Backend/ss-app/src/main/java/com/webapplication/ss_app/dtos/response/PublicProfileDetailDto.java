package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import com.webapplication.ss_app.dtos.enums.Orientation;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicProfileDetailDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long adId;
	private String profileName;
	private String adTitle;
	private String slug;
	private String zoneSlug;
	private String verificationLevel;
	private boolean photosVerified;
	private Instant ageVerifiedAt;
	private Instant identityVerifiedAt;
	private Instant photosVerifiedAt;
	private String headline;
	private String aboutShort;
	private String aboutLong;
	private Integer age;
	private String city;
	private String country;
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private Orientation orientation;
	private String phoneCountryCode;
	private String phoneNumber;
	private String website;
	private String contactInstructions;
	private BigDecimal basicRate;
	private String currency;
	private boolean availableAllDay;
	private boolean availableNow;
	private boolean cleanHistory;
	private String profileAlias;
	private String coverUrl;
	private Long coverPhotoId;
	private String headlineEn;
	private String aboutShortEn;
	private PublicVideoDto video;
	private LocalTime scheduleFrom;
	private LocalTime scheduleTo;
	private List<String> services;
	private List<String> departures;
	private List<String> channels;
	private List<String> modalities;
	private List<PublicProfilePhotoDto> photos;
}
