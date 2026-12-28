package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentOrderDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long accountId;
	private String accountEmail;
	private int credits;
	private long amountCop;
	private String status;
	private String method;
	private String note;
	private String orderType;
	private String planCode;
	private int periodMonths;
	private String rejectionReason;
	private Instant createdAt;
	private Instant reviewedAt;
	private String reviewedBy;
	private boolean hasProof;
}
