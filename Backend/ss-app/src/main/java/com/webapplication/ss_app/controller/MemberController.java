package com.webapplication.ss_app.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.MemberProfileDto;
import com.webapplication.ss_app.service.interfaz.MemberService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Miembros", description = "Perfil y preferencias de las cuentas member")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

	private final MemberService memberService;

	@GetMapping("/me")
	public ResponseEntity<MemberProfileDto> getMyProfile(Authentication authentication) {
		return ResponseEntity.ok(memberService.getMyProfile(authentication.getName()));
	}

	@PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<MemberProfileDto> uploadAvatar(Authentication authentication,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(memberService.uploadAvatar(authentication.getName(), file));
	}
}
