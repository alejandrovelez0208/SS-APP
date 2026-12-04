package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.MemberPreferenceType;

import lombok.Data;

@Data
public class UserRequest implements Serializable {

	private static final long serialVersionUID = 58174082483067019L;

	private String email;
	private String password;
	private AccountType accountType;
	private String userName;
	private Gender identity;
	private MemberPreferenceType preference;

}
