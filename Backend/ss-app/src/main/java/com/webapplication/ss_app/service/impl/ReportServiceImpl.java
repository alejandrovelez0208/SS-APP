package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.dtos.request.ProfileReportRequest;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileReport;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.ReportService;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

	private final ProfileReportRepository reportRepository;

	private final ProfileRepository profileRepository;

	private final ModerationAuditService moderationAuditService;

	@Override
	@Transactional
	public ProfileReportDto create(Long profileId, String reporterEmail, ProfileReportRequest request) {
		Profile profile = profileRepository.findById(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

		ProfileReport report = new ProfileReport();
		report.setProfile(profile);
		report.setReporterEmail(reporterEmail);
		report.setReason(request.getReason().trim());
		report.setDetails(request.getDetails() == null ? null : request.getDetails().trim());

		return toDto(reportRepository.save(report));
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProfileReportDto> list(ReportStatus status) {
		List<ProfileReport> reports = status == null
				? reportRepository.findAllByOrderByCreatedAtDesc()
				: reportRepository.findByStatusOrderByCreatedAtAsc(status);
		return reports.stream().map(this::toDto).toList();
	}

	@Override
	@Transactional
	public ProfileReportDto review(Long id, ReportStatus status, boolean hideProfile, String reviewedBy) {
		ProfileReport report = reportRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Report not found: " + id));

		report.setStatus(status);
		report.setReviewedBy(reviewedBy);
		report.setReviewedAt(Instant.now());

		if (hideProfile) {
			Profile profile = report.getProfile();
			profile.setStatus(ProfileStatus.INACTIVE);
			profileRepository.save(profile);
		}

		moderationAuditService.record(reviewedBy, "REPORT_REVIEW", "REPORT", String.valueOf(id),
				status + (hideProfile ? " (profile hidden)" : ""));

		return toDto(reportRepository.save(report));
	}

	private ProfileReportDto toDto(ProfileReport report) {
		return ProfileReportDto.builder()
				.id(report.getId())
				.profileId(report.getProfile().getId())
				.profileName(report.getProfile().getProfileName())
				.reporterEmail(report.getReporterEmail())
				.reason(report.getReason())
				.details(report.getDetails())
				.status(report.getStatus())
				.createdAt(report.getCreatedAt())
				.reviewedAt(report.getReviewedAt())
				.reviewedBy(report.getReviewedBy())
				.build();
	}
}
