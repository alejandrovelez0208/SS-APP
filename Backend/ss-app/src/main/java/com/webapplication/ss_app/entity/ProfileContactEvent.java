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
import lombok.EqualsAndHashCode;

@Data
@Entity
@Table(name = "profile_contact_event")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class ProfileContactEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@Column(name = "profile_id", nullable = false)
	private Long profileId;

	@Column(name = "ad_id")
	private Long adId;

	@Column(name = "event_type", nullable = false, length = 20)
	private String eventType;

	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant occurredAt;

	@Column(name = "ip_hash", length = 64)
	private String ipHash;

	@Column(name = "user_agent_hash", length = 64)
	private String userAgentHash;

	@PrePersist
	void onCreate() {
		occurredAt = Instant.now();
	}
}
