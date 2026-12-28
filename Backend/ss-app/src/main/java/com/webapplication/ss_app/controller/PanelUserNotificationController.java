package com.webapplication.ss_app.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.webapplication.ss_app.dtos.response.UserNotificationDto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.impl.ModerationTakedownService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/panel/notifications")
@RequiredArgsConstructor
public class PanelUserNotificationController {
	private final ModerationTakedownService takedownService;
	private final UserRepository userRepository;

	@GetMapping
	public ResponseEntity<Map<String, Object>> list(Authentication authentication) {
		Long accountId = accountId(authentication);
		if (accountId == null) {
			return ResponseEntity.ok(Map.of("notifications", List.of()));
		}
		return ResponseEntity.ok(Map.of("notifications", takedownService.unreadNotifications(accountId)));
	}

	@PostMapping("/{id:\\d+}/read")
	public ResponseEntity<Void> read(@PathVariable Long id, Authentication authentication) {
		Long accountId = accountId(authentication);
		if (accountId != null) {
			takedownService.markNotificationRead(id, accountId);
		}
		return ResponseEntity.noContent().build();
	}

	private Long accountId(Authentication authentication) {
		if (authentication == null) return null;
		return userRepository.findByEmail(authentication.getName()).map(User::getAccount)
				.map(account -> account.getIdAccount()).orElse(null);
	}
}
