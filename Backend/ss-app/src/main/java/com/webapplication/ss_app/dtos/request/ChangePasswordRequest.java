package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangePasswordRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	@NotBlank(message = "La contraseña actual es obligatoria")
	private String currentPassword;

	@NotBlank(message = "La nueva contraseña es obligatoria")
	private String newPassword;

}
