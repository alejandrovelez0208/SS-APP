package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class VerificationSessionDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String sessionId;

	private String url;
}
