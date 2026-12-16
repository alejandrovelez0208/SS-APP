package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VerificationAppealRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "Appeal reason is required")
	@Size(max = 500, message = "Appeal reason is too long")
	private String reason;
}
