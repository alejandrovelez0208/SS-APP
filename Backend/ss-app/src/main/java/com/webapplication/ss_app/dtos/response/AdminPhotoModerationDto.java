package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminPhotoModerationDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private String profileName;
	private String url;
	private ModerationStatus moderationStatus;
	private String rejectionReason;
	private Instant createdAt;
}
