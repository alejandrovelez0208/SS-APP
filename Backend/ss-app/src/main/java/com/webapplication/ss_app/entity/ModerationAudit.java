package com.webapplication.ss_app.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "moderation_audit")
public class ModerationAudit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "actor_email", nullable = false, length = 255)
	private String actorEmail;

	@Column(nullable = false, length = 80)
	private String action;

	@Column(name = "target_type", nullable = false, length = 40)
	private String targetType;

	@Column(name = "target_id", length = 64)
	private String targetId;

	@Column(length = 1000)
	private String details;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
