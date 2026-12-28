package com.webapplication.ss_app.dtos.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ModerationTakedownDto {
	private Long id;
	private String entityType;
	private Long entityId;
	private Long accountId;
	private String action;
	private String previousStatus;
	private String snapshotJson;
	private String internalNote;
	private String userReason;
	private String actor;
	private Instant createdAt;
	private Instant restoredAt;
	private String restoredBy;
}
