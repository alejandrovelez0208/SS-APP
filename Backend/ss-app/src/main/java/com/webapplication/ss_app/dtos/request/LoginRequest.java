package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest implements Serializable {

	private static final long serialVersionUID = -5009223467780544787L;

	@NotBlank(message = "El correo electrónico es obligatorio")
	@Email(message = "Ingresa un correo electrónico válido")
	private String email;

	@NotBlank(message = "La contraseña es obligatoria")
	private String password;
}
