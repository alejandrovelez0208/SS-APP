package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordRequest implements Serializable {

	private static final long serialVersionUID = -4712794204180626706L;

	@NotBlank(message = "El token es obligatorio")
	private String token;

	@NotBlank(message = "La nueva contraseña es obligatoria")
	@Size(min = 6, message = "La nueva contraseña debe tener al menos 6 caracteres")
	private String newPassword;
}
