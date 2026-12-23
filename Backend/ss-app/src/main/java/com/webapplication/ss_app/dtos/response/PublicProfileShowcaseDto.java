package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicProfileShowcaseDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String profileAlias;
	private Integer age;
	private String gender;
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private String orientation;
	private Integer bustCm;
	private Integer waistCm;
	private Integer hipsCm;
	private String country;
	private String nationality;
	private String website;
	private String contactInstructions;
	private List<String> channels;
	private String verificationLevel;
	private boolean photosVerified;
	private Instant ageVerifiedAt;
	private Instant identityVerifiedAt;
	private Instant photosVerifiedAt;
	private boolean cleanHistory;
	private PublicVideoDto video;
	private List<PublicProfilePhotoDto> photos;
}
