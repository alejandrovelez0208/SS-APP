package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminPhotoModerationRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotNull(message = "Moderation status is required")
	private ModerationStatus status;

	private String reason;
}
