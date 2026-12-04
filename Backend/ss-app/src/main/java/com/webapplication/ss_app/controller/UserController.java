package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.UserDetailDto;
import com.webapplication.ss_app.dtos.UserDto;
import com.webapplication.ss_app.dtos.enums.Role;
import com.webapplication.ss_app.dtos.request.UserStatusRequest;
import com.webapplication.ss_app.dtos.response.UserOverviewDto;
import com.webapplication.ss_app.service.interfaz.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Usuarios", description = "Gesti?n administrativa de usuarios")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;

	@GetMapping("/get-all")
	public ResponseEntity<List<UserDto>> getAllUsers() {
		return ResponseEntity.ok(userService.getAllUsers());
	}

	@GetMapping("/page")
	public ResponseEntity<Page<UserDto>> getUsersPage(@RequestParam(required = false) String search,
			@RequestParam(required = false) Boolean enabled, @RequestParam(required = false) Role role,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(userService.getUsersPage(search, enabled, role, page, size));
	}

	@GetMapping("/overview")
	public ResponseEntity<UserOverviewDto> getOverview() {
		return ResponseEntity.ok(userService.getUsersOverview());
	}

	@GetMapping("/{id}")
	public ResponseEntity<UserDetailDto> getUserDetail(@PathVariable Long id) {
		return ResponseEntity.ok(userService.getUserDetail(id));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<UserDto> updateStatus(@PathVariable Long id,
			@Valid @RequestBody UserStatusRequest request) {
		return ResponseEntity.ok(userService.updateStatus(id, request.getEnabled()));
	}
}
