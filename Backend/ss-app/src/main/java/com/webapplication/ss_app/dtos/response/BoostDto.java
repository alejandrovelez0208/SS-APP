package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BoostDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private String profileName;
	private Instant startsAt;
	private Instant endsAt;
	private boolean active;
	private String source;
}
