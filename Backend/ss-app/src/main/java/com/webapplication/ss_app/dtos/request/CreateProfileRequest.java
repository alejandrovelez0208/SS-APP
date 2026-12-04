package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateProfileRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Profile name is required")
	@Size(max = 100, message = "Profile name is too long")
	private String profileName;
}
