package com.webapplication.ss_app.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Solicitud de verificación de identidad y edad.
 *
 * <p>
 * Puede ser de cuenta (responsable) o de perfil (persona que aparece). Los
 * documentos viven en {@link VerificationDocument} y se purgan a los 30 días.
 */
@Data
@Entity
@Table(name = "verification_request")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class VerificationRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false)
	private Account account;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "identity_id")
	private VerifiedIdentity identity;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "profile_id")
	private Profile profile;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VerificationLevel level;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VerificationRequestStatus status = VerificationRequestStatus.PENDING;

	@Enumerated(EnumType.STRING)
	@Column(name = "document_type", length = 40)
	private IdentityDocumentType documentType;

	@Column(name = "document_hash", length = 64)
	private String documentHash;

	@Column(name = "birth_date")
	private LocalDate birthDate;

	@Column(length = 40)
	private String provider = "MANUAL";

	@Column(name = "provider_reference", length = 120)
	private String providerReference;

	@Column(name = "provider_event_id", length = 64)
	private String providerEventId;

	@Column(name = "provider_event_at")
	private Instant providerEventAt;

	@Column(name = "provider_checks", length = 500)
	private String providerChecks;

	@Column(name = "risk_score")
	private Integer riskScore;

	@Column(name = "age_verified", nullable = false)
	private boolean ageVerified = false;

	@Column(nullable = false)
	private boolean escalated = false;

	@Column(name = "escalated_at")
	private Instant escalatedAt;

	@Column(name = "escalated_by", length = 255)
	private String escalatedBy;

	@Column(name = "escalation_reason", length = 255)
	private String escalationReason;

	@Column(name = "rejection_reason", length = 255)
	private String rejectionReason;

	@Column(name = "submitted_at", nullable = false)
	private Instant submittedAt;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "reviewed_by", length = 255)
	private String reviewedBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<VerificationDocument> documents = new ArrayList<>();

	@PrePersist
	void onCreate() {
		createdAt = updatedAt = Instant.now();
		if (submittedAt == null) {
			submittedAt = createdAt;
		}
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public boolean isPending() {
		return status == VerificationRequestStatus.PENDING;
	}
}
