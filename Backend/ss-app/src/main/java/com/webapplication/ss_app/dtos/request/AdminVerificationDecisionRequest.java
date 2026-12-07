package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminVerificationDecisionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Status is required")
	private VerificationRequestStatus status;

	private String reason;
}
