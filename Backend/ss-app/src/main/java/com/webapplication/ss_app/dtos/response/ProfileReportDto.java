package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.ReportStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfileReportDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private Long adId;
	private String profileName;
	private String reporterEmail;
	private String reason;
	private String details;
	private boolean urgent;
	private long ageMinutes;
	private ReportStatus status;
	private Instant createdAt;
	private Instant reviewedAt;
	private String reviewedBy;
}
