package com.webapplication.ss_app.dtos.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserNotificationDto {
	private Long id;
	private String type;
	private String title;
	private String message;
	private String reason;
	private String entityType;
	private Long entityId;
	private String actionUrl;
	private Instant createdAt;
	private Instant readAt;
}
