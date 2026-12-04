package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.MemberPreferenceType;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MemberProfileDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String email;
	private String userName;
	private Gender identity;
	private MemberPreferenceType preference;
	private String avatarUrl;
}
