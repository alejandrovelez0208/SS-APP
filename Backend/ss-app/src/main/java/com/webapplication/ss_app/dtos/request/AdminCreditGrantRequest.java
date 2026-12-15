package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminCreditGrantRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Account id is required")
	private Long accountId;

	private int credits;

	private String reason;
}
