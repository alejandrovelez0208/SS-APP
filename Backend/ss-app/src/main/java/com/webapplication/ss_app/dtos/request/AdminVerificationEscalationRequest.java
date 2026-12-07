package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import lombok.Data;

@Data
public class AdminVerificationEscalationRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private String reason;
}
