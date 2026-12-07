package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VerificationOverviewDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean accountVerified;
	private boolean profileVerificationAvailable;
	private int pendingCount;
	private List<VerificationDto> requests;
}
