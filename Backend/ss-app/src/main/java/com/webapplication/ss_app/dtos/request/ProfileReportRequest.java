package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileReportRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "El motivo es obligatorio")
	@Size(max = 80, message = "El motivo es demasiado largo")
	private String reason;

	@Size(max = 1000, message = "El detalle es demasiado largo")
	private String details;
}
