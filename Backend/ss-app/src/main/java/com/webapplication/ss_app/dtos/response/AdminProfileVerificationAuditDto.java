package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.VerificationStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminProfileVerificationAuditDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String changedBy;
	private VerificationStatus previousStatus;
	private VerificationStatus newStatus;
	private String reason;
	private Instant changedAt;
}
