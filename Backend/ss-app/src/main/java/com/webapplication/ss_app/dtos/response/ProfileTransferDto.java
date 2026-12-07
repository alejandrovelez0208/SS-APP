package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfileTransferDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private String profileName;
	private String fromAccountName;
	private String fromAccountEmail;
	private String toAccountName;
	private String toAccountEmail;
	private String requestedByEmail;
	private String reason;
	private String status;
	private Instant createdAt;
	private Instant resolvedAt;
	private String resolvedBy;
	private String resolutionNote;

	public boolean isOpen() {
		return "PENDING".equals(status) || "ESCALATED".equals(status);
	}
}
