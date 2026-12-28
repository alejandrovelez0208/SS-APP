package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.MemberPreferenceType;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRequest implements Serializable {

	private static final long serialVersionUID = 58174082483067019L;

	@NotBlank(message = "El correo electrónico es obligatorio")
	@Email(message = "Ingresa un correo electrónico válido")
	@Size(max = 255, message = "El correo electrónico es demasiado largo")
	private String email;

	@NotBlank(message = "La contraseña es obligatoria")
	@Size(max = 100, message = "La contraseña es demasiado larga")
	private String password;

	private AccountType accountType;

	@NotBlank(message = "El nombre de usuario es obligatorio")
	@Size(max = 100, message = "El nombre de usuario es demasiado largo")
	private String userName;

	private Gender identity;
	private MemberPreferenceType preference;

	@AssertTrue(message = "Debes aceptar los términos y la política de privacidad")
	private Boolean termsAccepted;

}
