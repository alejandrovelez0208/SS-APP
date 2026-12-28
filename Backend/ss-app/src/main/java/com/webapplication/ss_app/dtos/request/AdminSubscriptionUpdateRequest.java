package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;
import java.time.Instant;

import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminSubscriptionUpdateRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "El plan es obligatorio")
	private String planCode;

	private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

	private Instant endsAt;
}
