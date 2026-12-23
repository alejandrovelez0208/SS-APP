package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.Orientation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Past;
import lombok.Data;

/**
 * Actualizacion parcial del perfil (datos de la persona). Los campos nulos no
 * se modifican. Los campos del anuncio se editan exclusivamente en /panel/listings.
 */
@Data
public class ProfileUpdateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private String profileName;
	private Gender gender;
	private LocalDate birthDate;
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private Orientation orientation;
	private String country;
	private String nationality;
	private String phoneCountryCode;
	private String phoneNumber;
	private String website;

	@jakarta.validation.constraints.Size(max = 300, message = "Contact instructions must be at most 300 characters")
	private String contactInstructions;

	private Set<Long> channelIds;

	@Min(value = 20, message = "Bust must be at least 20 cm")
	@Max(value = 300, message = "Bust must not exceed 300 cm")
	private Integer bustCm;

	@Min(value = 20, message = "Waist must be at least 20 cm")
	@Max(value = 300, message = "Waist must not exceed 300 cm")
	private Integer waistCm;

	@Min(value = 20, message = "Hips must be at least 20 cm")
	@Max(value = 300, message = "Hips must not exceed 300 cm")
	private Integer hipsCm;
}
