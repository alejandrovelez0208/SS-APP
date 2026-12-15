package com.webapplication.ss_app.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.ArrayList;
import java.util.List;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.request.AdminProfileBulkStatusRequest;
import com.webapplication.ss_app.dtos.request.AdminProfileStatusUpdateRequest;
import com.webapplication.ss_app.dtos.request.AdminProfileVerificationUpdateRequest;
import com.webapplication.ss_app.dtos.response.AdminProfileDetailDto;
import com.webapplication.ss_app.dtos.response.AdminProfileBulkResultDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePageDto;
import com.webapplication.ss_app.dtos.response.AdminProfileStatusAuditDto;
import com.webapplication.ss_app.dtos.response.AdminProfileSummaryDto;
import com.webapplication.ss_app.dtos.response.AdminProfileVerificationAuditDto;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.InvalidProfileStatusException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.service.interfaz.AdminProfileService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Perfiles", description = "Listado, detalle, estado y auditor?a de perfiles")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/profiles")
@RequiredArgsConstructor
public class AdminProfileController {

	private final AdminProfileService adminProfileService;

	@GetMapping
	public ResponseEntity<List<AdminProfileSummaryDto>> getAll(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) AccountType accountType,
			@RequestParam(required = false) ProfileStatus status,
			@RequestParam(required = false) VerificationStatus verificationStatus) {
		return ResponseEntity
				.ok(adminProfileService.getAllProfiles(search, accountType, status, verificationStatus));
	}

	@GetMapping("/page")
	public ResponseEntity<AdminProfilePageDto> getPage(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) AccountType accountType,
			@RequestParam(required = false) ProfileStatus status,
			@RequestParam(required = false) VerificationStatus verificationStatus,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(adminProfileService.getProfilesPage(search, accountType, status,
				verificationStatus, page, size));
	}

	@GetMapping("/{id:\\d+}")
	public ResponseEntity<AdminProfileDetailDto> getById(@PathVariable Long id) {
		return ResponseEntity.ok(adminProfileService.getById(id));
	}

	@PatchMapping("/{id:\\d+}/status")
	public ResponseEntity<AdminProfileSummaryDto> updateStatus(@PathVariable Long id,
			@Valid @RequestBody AdminProfileStatusUpdateRequest request, Authentication authentication) {
		return ResponseEntity.ok(adminProfileService.updateStatus(id, request.getStatus(), request.getReason(),
				authentication.getName()));
	}

	@PatchMapping("/bulk-status")
	public ResponseEntity<AdminProfileBulkResultDto> bulkUpdateStatus(
			@Valid @RequestBody AdminProfileBulkStatusRequest request, Authentication authentication) {
		AdminProfileBulkResultDto result = new AdminProfileBulkResultDto();

		for (Long id : request.getIds()) {
			try {
				adminProfileService.updateStatus(id, request.getStatus(), request.getReason(),
						authentication.getName());
				result.getSucceeded().add(id);
			} catch (BusinessRuleException | InvalidProfileStatusException | ResourceNotFoundException exception) {
				result.getFailed().add(new AdminProfileBulkResultDto.AdminProfileBulkFailureDto(id,
						exception.getMessage()));
			}
		}

		return ResponseEntity.ok(result);
	}

	@GetMapping("/{id:\\d+}/status-history")
	public ResponseEntity<List<AdminProfileStatusAuditDto>> getStatusHistory(@PathVariable Long id) {
		return ResponseEntity.ok(adminProfileService.getStatusHistory(id));
	}

	@PatchMapping("/{id:\\d+}/verification")
	public ResponseEntity<AdminProfileSummaryDto> updateVerification(@PathVariable Long id,
			@Valid @RequestBody AdminProfileVerificationUpdateRequest request, Authentication authentication) {
		return ResponseEntity.ok(adminProfileService.updateVerification(id, request.getStatus(),
				request.getReason(), authentication.getName()));
	}

	@PatchMapping("/{id:\\d+}/photos-verification")
	public ResponseEntity<AdminProfileSummaryDto> updatePhotosVerification(@PathVariable Long id,
			@RequestParam boolean verified, Authentication authentication) {
		return ResponseEntity.ok(
				adminProfileService.updatePhotosVerification(id, verified, authentication.getName()));
	}

	@GetMapping("/{id:\\d+}/verification-history")
	public ResponseEntity<List<AdminProfileVerificationAuditDto>> getVerificationHistory(@PathVariable Long id) {
		return ResponseEntity.ok(adminProfileService.getVerificationHistory(id));
	}

	@GetMapping("/export")
	public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String search,
			@RequestParam(required = false) AccountType accountType,
			@RequestParam(required = false) ProfileStatus status,
			@RequestParam(required = false) VerificationStatus verificationStatus) {
		List<AdminProfileSummaryDto> profiles = adminProfileService.getAllProfiles(search, accountType, status,
				verificationStatus);

		StringBuilder csv = new StringBuilder(
				"id,profileName,accountName,accountEmail,status,verificationStatus,city,country,complete,updatedAt\n");
		for (AdminProfileSummaryDto profile : profiles) {
			csv.append(profile.getId()).append(',')
					.append(escape(profile.getProfileName())).append(',')
					.append(escape(profile.getAccountName())).append(',')
					.append(escape(profile.getAccountEmail())).append(',')
					.append(profile.getStatus()).append(',')
					.append(profile.getVerificationStatus()).append(',')
					.append(escape(profile.getCity())).append(',')
					.append(escape(profile.getCountry())).append(',')
					.append(profile.isComplete()).append(',')
					.append(profile.getUpdatedAt()).append('\n');
		}

		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"profiles.csv\"")
				.contentType(MediaType.parseMediaType("text/csv"))
				.body(csv.toString().getBytes(StandardCharsets.UTF_8));
	}

	private String escape(String value) {
		if (value == null) {
			return "";
		}
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}
}
