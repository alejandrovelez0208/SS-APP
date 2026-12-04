package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.MessageResponse;
import com.webapplication.ss_app.service.interfaz.ProfileBlockService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileBlockController {

	private final ProfileBlockService profileBlockService;

	@GetMapping("/blocked")
	public ResponseEntity<List<Long>> getBlocked(Authentication authentication) {
		return ResponseEntity.ok(profileBlockService.getBlockedProfileIds(authentication.getName()));
	}

	@PostMapping("/{id:\\d+}/block")
	public ResponseEntity<MessageResponse> block(@PathVariable Long id, Authentication authentication) {
		profileBlockService.block(authentication.getName(), id);
		return ResponseEntity.ok(new MessageResponse("Profile blocked"));
	}

	@DeleteMapping("/{id:\\d+}/block")
	public ResponseEntity<MessageResponse> unblock(@PathVariable Long id, Authentication authentication) {
		profileBlockService.unblock(authentication.getName(), id);
		return ResponseEntity.ok(new MessageResponse("Profile unblocked"));
	}
}
