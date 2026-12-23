package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.Orientation;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;

import lombok.Builder;
import lombok.Data;

/**
 * Perfil = datos de la persona (RF-37). No incluye campos del anuncio.
 */
@Data
@Builder
public class ProfileResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String profileName;

	private Gender gender;

	/** Edad calculada en servidor desde birthDate; nunca se guarda. */
	private Integer age;

	private LocalDate birthDate;
	private boolean birthDateEstimated;
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private Orientation orientation;
	private Integer bustCm;
	private Integer waistCm;
	private Integer hipsCm;

	private String country;
	private String nationality;
	private String phoneCountryCode;
	private String phoneNumber;
	private String website;
	private String contactInstructions;

	private Set<Long> channelIds;

	private ProfileStatus status;
	private VerificationStatus verificationStatus;
	private Instant completedAt;
	private Instant updatedAt;
	private boolean complete;
	private List<ProfilePhotoResponse> photos;
}
