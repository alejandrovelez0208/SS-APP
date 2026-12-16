package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfileVideoResponseDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private String profileName;
	private String url;
	private String moderationStatus;
	private String rejectionReason;
	private double durationSeconds;
	private long sizeBytes;
	private Instant createdAt;
}
