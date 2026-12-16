package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicProfilePhotoDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String url;
	@JsonProperty("isCover")
	private boolean cover;
	private Integer sortOrder;
	private boolean photosVerified;
}
