package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.VerificationStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminProfileVerificationUpdateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Verification status is required")
	private VerificationStatus status;

	private String reason;
}
