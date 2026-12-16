package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WeeklyNotificationDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean optIn;
	private boolean whatsappOptIn;
	private String email;
}
