package com.webapplication.ss_app.entity;

import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.ReportStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "profile_report")
public class ProfileReport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profile_id", nullable = false)
	private Profile profile;

	@Column(name = "reporter_email", length = 255)
	private String reporterEmail;

	@Column(name = "ad_id")
	private Long adId;

	@Column(nullable = false)
	private boolean urgent = false;

	@Column(name = "reporter_ip_hash", length = 64)
	private String reporterIpHash;

	@Column(nullable = false, length = 80)
	private String reason;

	@Column(length = 1000)
	private String details;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReportStatus status = ReportStatus.PENDING;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "reviewed_by", length = 255)
	private String reviewedBy;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
