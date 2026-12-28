package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.dtos.request.AdminReportUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.service.interfaz.ReportService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Reportes", description = "Cola de reportes de perfiles")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

	private final ReportService reportService;

	@GetMapping
	public ResponseEntity<List<ProfileReportDto>> list(@RequestParam(required = false) ReportStatus status) {
		return ResponseEntity.ok(reportService.list(status));
	}

	@PatchMapping("/{id:\\d+}")
	public ResponseEntity<ProfileReportDto> review(@PathVariable Long id,
			@Valid @RequestBody AdminReportUpdateRequest request, Authentication authentication) {
		return ResponseEntity.ok(reportService.review(id, request.getStatus(), request.isHideProfile(),
				request.getNote(), authentication.getName()));
	}
}
