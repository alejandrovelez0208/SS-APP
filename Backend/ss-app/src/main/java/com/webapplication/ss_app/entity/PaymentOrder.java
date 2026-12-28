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
@Table(name = "payment_order")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PaymentOrder {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private Long id;

	@Column(name = "account_id", nullable = false)
	private Long accountId;

	@Column(name = "pack_id")
	private Long packId;

	@Column(name = "order_type", nullable = false, length = 20)
	private String orderType = "CREDIT_PACK";

	@Column(name = "plan_code", length = 40)
	private String planCode;

	@Column(name = "period_months", nullable = false)
	private int periodMonths = 1;

	@Column(name = "rejection_reason", length = 500)
	private String rejectionReason;

	@Column(nullable = false)
	private int credits;

	@Column(name = "amount_cop", nullable = false)
	private long amountCop;

	@Column(nullable = false, length = 20)
	private String status = "PENDING";

	@Column(nullable = false, length = 20)
	private String method = "TRANSFER";

	@Column(name = "proof_storage_key", length = 255)
	private String proofStorageKey;

	@Column(length = 500)
	private String note;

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
