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

	@NotBlank(message = "Email is required")
	@Email(message = "Enter a valid email")
	@Size(max = 255, message = "Email is too long")
	private String email;

	@NotBlank(message = "Password is required")
	@Size(max = 100, message = "Password is too long")
	private String password;

	private AccountType accountType;

	@NotBlank(message = "User name is required")
	@Size(max = 100, message = "User name is too long")
	private String userName;

	private Gender identity;
	private MemberPreferenceType preference;

	@AssertTrue(message = "Debes aceptar los términos y la política de privacidad")
	private Boolean termsAccepted;

}
