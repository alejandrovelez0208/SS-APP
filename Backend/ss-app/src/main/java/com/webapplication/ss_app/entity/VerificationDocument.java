package com.webapplication.ss_app.entity;

import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.VerificationDocumentKind;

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
 * Archivo privado asociado a una solicitud. La clave apunta al bucket privado,
 * nunca al bucket público de fotos de perfil.
 */
@Data
@Entity
@Table(name = "verification_document")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class VerificationDocument {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "request_id", nullable = false)
	private VerificationRequest request;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private VerificationDocumentKind kind;

	@Column(name = "storage_key", nullable = false, length = 255)
	private String storageKey;

	@Column(name = "content_type", length = 80)
	private String contentType;

	@Column(name = "size_bytes")
	private Long sizeBytes;

	@Column(name = "purge_after")
	private Instant purgeAfter;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
