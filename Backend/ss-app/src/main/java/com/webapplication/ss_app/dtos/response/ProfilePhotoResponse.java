package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfilePhotoResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String url;
	@JsonProperty("isCover")
	private boolean cover;
	private Integer sortOrder;
	private ModerationStatus moderationStatus;
	private PhotoVisibility visibility;
	private String rejectionReason;
}
