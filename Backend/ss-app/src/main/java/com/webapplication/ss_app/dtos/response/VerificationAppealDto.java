package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VerificationAppealDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long requestId;
	private String reason;
	private String status;
	private Instant createdAt;
	private Instant resolvedAt;
	private String resolvedBy;
}
