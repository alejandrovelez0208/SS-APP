package com.webapplication.ss_app.service.interfaz;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.MemberProfileDto;

public interface MemberService {

	MemberProfileDto getMyProfile(String email);

	MemberProfileDto uploadAvatar(String email, MultipartFile file);
}
