package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdPhotoCandidateDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String url;
	private String moderationStatus;
	private String rejectionReason;
	private int sortOrder;
	private boolean cover;
	private boolean photosVerified;
}
