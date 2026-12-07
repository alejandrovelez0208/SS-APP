package com.webapplication.ss_app.entity;

import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.ConsentStatus;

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
import lombok.EqualsAndHashCode;

/**
 * Autorización de una persona para ser publicada en un perfil.
 *
 * <p>
 * El perfil pertenece a la persona; la cuenta solo lo administra. Por eso el
 * consentimiento se guarda por perfil y puede revocarse.
 */
@Data
@Entity
@Table(name = "profile_consent")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class ProfileConsent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profile_id", nullable = false)
	private Profile profile;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "identity_id")
	private VerifiedIdentity identity;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ConsentStatus status = ConsentStatus.PENDING;

	@Column(name = "consent_version", nullable = false, length = 20)
	private String consentVersion;

	@Column(name = "accepted_at")
	private Instant acceptedAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
