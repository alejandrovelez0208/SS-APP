package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DiditRefreshRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Request id is required")
	private Long requestId;
}
