package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AvailableNowDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean availableNow;
	private Instant availableNowUntil;
}
