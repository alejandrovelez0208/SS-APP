package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AppOptionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Group is required")
	private String groupCode;

	@NotBlank(message = "Value is required")
	private String optionValue;

	@NotBlank(message = "Label is required")
	private String label;

	private String description;

	private String imageUrl;

	private String icon;

	private Integer sortOrder;

	private Boolean active;
}