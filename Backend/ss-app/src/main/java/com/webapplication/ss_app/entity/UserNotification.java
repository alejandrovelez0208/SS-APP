package com.webapplication.ss_app.entity;

import java.time.Instant;
import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "user_notification")
public class UserNotification {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "account_id", nullable = false)
	private Long accountId;
	@Column(nullable = false, length = 40)
	private String type;
	@Column(nullable = false, length = 200)
	private String title;
	@Column(length = 1000)
	private String message;
	@Column(length = 500)
	private String reason;
	@Column(name = "entity_type", length = 20)
	private String entityType;
	@Column(name = "entity_id")
	private Long entityId;
	@Column(name = "action_url", length = 255)
	private String actionUrl;
	@Column(name = "read_at")
	private Instant readAt;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "created_by", length = 255)
	private String createdBy;

	@PrePersist
	void onCreate() {
		if (createdAt == null) createdAt = Instant.now();
	}
}
