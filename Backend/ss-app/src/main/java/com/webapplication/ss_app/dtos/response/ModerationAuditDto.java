package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ModerationAuditDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String actorEmail;
	private String action;
	private String targetType;
	private String targetId;
	private String details;
	private Instant createdAt;
}
