package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VerificationDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String level;
	private String status;
	private String provider;
	private String documentType;
	private boolean ageVerified;
	private Long profileId;
	private String profileName;
	private String accountName;
	private String accountEmail;
	private Instant submittedAt;
	private Instant reviewedAt;
	private String reviewedBy;
	private String rejectionReason;
	private boolean escalated;
	private Instant escalatedAt;
	private String escalatedBy;
	private String escalationReason;
	private String appealStatus;
	private List<VerificationDocumentDto> documents;
}
