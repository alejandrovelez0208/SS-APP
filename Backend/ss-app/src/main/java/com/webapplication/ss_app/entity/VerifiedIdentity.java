package com.webapplication.ss_app.entity;

import java.time.Instant;
import java.time.LocalDate;

import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Persona real verificada.
 *
 * <p>
 * No guarda el número de documento ni imágenes: solo el tipo, un hash
 * irreversible y la fecha de nacimiento necesaria para acreditar la mayoría de
 * edad.
 */
@Data
@Entity
@Table(name = "verified_identity")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class VerifiedIdentity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "document_type", nullable = false, length = 40)
	private IdentityDocumentType documentType;

	@Column(name = "document_hash", nullable = false, unique = true, length = 64)
	private String documentHash;

	@Column(name = "birth_date", nullable = false)
	private LocalDate birthDate;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		createdAt = updatedAt = Instant.now();
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public boolean isAdult() {
		return birthDate != null && !birthDate.isAfter(LocalDate.now().minusYears(18));
	}
}
