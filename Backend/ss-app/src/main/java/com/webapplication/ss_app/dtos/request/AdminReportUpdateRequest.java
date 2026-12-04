package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.ReportStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminReportUpdateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Status is required")
	private ReportStatus status;

	private boolean hideProfile;
}
