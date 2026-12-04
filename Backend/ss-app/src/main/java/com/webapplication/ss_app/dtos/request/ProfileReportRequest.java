package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileReportRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Reason is required")
	@Size(max = 80, message = "Reason is too long")
	private String reason;

	@Size(max = 1000, message = "Details are too long")
	private String details;
}
