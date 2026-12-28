package com.webapplication.ss_app.entity;

import java.time.Instant;
import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "moderation_takedown")
public class ModerationTakedown {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "entity_type", nullable = false, length = 20)
	private String entityType;
	@Column(name = "entity_id", nullable = false)
	private Long entityId;
	@Column(name = "account_id")
	private Long accountId;
	@Column(nullable = false, length = 20)
	private String action;
	@Column(name = "previous_status", length = 30)
	private String previousStatus;
	@Column(name = "snapshot_json", columnDefinition = "TEXT")
	private String snapshotJson;
	@Column(name = "internal_note", length = 500)
	private String internalNote;
	@Column(name = "user_reason", length = 500)
	private String userReason;
	@Column(length = 255)
	private String actor;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "restored_at")
	private Instant restoredAt;
	@Column(name = "restored_by", length = 255)
	private String restoredBy;

	@PrePersist
	void onCreate() {
		if (createdAt == null) createdAt = Instant.now();
	}
}
