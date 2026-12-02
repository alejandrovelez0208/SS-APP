package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminProfileStatusAuditDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String changedBy;
	private ProfileStatus previousStatus;
	private ProfileStatus newStatus;
	private String reason;
	private Instant changedAt;
}
