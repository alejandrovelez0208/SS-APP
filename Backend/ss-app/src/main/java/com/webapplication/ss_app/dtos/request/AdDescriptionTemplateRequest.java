package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdDescriptionTemplateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Title is required")
	private String title;

	@NotBlank(message = "Summary is required")
	private String summary;

	@NotBlank(message = "Description is required")
	private String description;

	private Integer sortOrder;

	private Boolean active;
}