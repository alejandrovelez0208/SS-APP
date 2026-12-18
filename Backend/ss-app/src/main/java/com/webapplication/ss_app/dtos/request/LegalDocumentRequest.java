package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LegalDocumentRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Title is required")
	private String title;

	@NotBlank(message = "Body is required")
	private String body;

	@NotBlank(message = "Version is required")
	private String version;

	private Boolean active;
}