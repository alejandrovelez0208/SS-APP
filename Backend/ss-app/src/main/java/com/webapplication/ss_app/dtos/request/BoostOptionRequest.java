package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BoostOptionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Days is required")
	@Min(value = 1, message = "Days must be positive")
	private Integer days;

	@NotNull(message = "Credits is required")
	@Min(value = 0, message = "Credits cannot be negative")
	private Integer credits;

	@NotBlank(message = "Label is required")
	private String label;

	private Integer sortOrder;

	private Boolean active;
}