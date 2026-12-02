package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;
import java.util.List;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminProfileBulkStatusRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotEmpty(message = "At least one profile id is required")
	private List<Long> ids;

	@NotNull(message = "Status is required")
	private ProfileStatus status;

	private String reason;
}
