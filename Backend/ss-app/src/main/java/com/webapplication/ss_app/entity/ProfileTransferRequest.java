package com.webapplication.ss_app.entity;

import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.TransferStatus;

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
 * Solicitud para mover un perfil de una cuenta a otra.
 *
 * <p>
 * La inicia la cuenta destino; la aprueba la cuenta que hoy administra el
 * perfil. Si se rechaza, la solicitante puede escalar a soporte.
 */
@Data
@Entity
@Table(name = "profile_transfer_request")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class ProfileTransferRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "profile_id", nullable = false)
	private Profile profile;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "from_account_id", nullable = false)
	private Account fromAccount;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "to_account_id", nullable = false)
	private Account toAccount;

	@Column(name = "requested_by_email", nullable = false, length = 255)
	private String requestedByEmail;

	@Column(length = 500)
	private String reason;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TransferStatus status = TransferStatus.PENDING;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	@Column(name = "resolved_by", length = 255)
	private String resolvedBy;

	@Column(name = "resolution_note", length = 500)
	private String resolutionNote;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
