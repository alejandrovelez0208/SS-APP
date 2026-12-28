package com.webapplication.ss_app.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.dtos.request.ProfileReportRequest;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileReport;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.exception.TooManyAttemptsException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.ReportService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

	private final ProfileReportRepository reportRepository;

	private final ProfileRepository profileRepository;

	private final AdRepository adRepository;

	private final SiteConfigService siteConfigService;

	private final ModerationAuditService moderationAuditService;

	private final AdminAlertService adminAlertService;

	private final ModerationTakedownService moderationTakedownService;

	@Value("${app.contact.ip-salt:change-me}")
	private String ipSalt;

	@Value("${app.reports.rate-limit-per-hour:10}")
	private long reportRateLimit;

	@Override
	@Transactional
	public ProfileReportDto createForAd(Long adId, ProfileReportRequest request, String ip) {
		Ad ad = adRepository.findByIdWithDetails(adId)
				.orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + adId));
		if (ad.getStatus() != AdStatus.ACTIVE || ad.getProfile() == null) {
			throw new ResourceNotFoundException("Anuncio no encontrado: " + adId);
		}
		return saveReport(ad.getProfile(), ad.getId(), request, ip);
	}

	@Override
	@Transactional
	public ProfileReportDto createForProfile(Long profileId, ProfileReportRequest request, String ip) {
		Profile profile = profileRepository.findById(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado: " + profileId));
		return saveReport(profile, null, request, ip);
	}

	private ProfileReportDto saveReport(Profile profile, Long adId, ProfileReportRequest request, String ip) {
		String reason = request.getReason() == null ? "" : request.getReason().trim();
		if (reason.isBlank()) {
			throw new IllegalArgumentException("El motivo del reporte es obligatorio");
		}
		String ipHash = hashIp(ip);
		long limit = siteConfigService.longValue("reports_rate_limit_per_hour", reportRateLimit);
		if (limit <= 0) {
			limit = reportRateLimit > 0 ? reportRateLimit : 10;
		}
		if (ipHash != null) {
			long recent = reportRepository.countByReporterIpHashAndCreatedAtAfter(ipHash,
					Instant.now().minus(1, ChronoUnit.HOURS));
			if (recent >= limit) {
				throw new TooManyAttemptsException("Demasiados reportes. Intenta de nuevo más tarde.");
			}
		}

		ProfileReport report = new ProfileReport();
		report.setProfile(profile);
		report.setAdId(adId);
		report.setReporterIpHash(ipHash);
		report.setUrgent(isUrgentReason(reason));
		report.setReason(reason);
		report.setDetails(request.getDetails() == null || request.getDetails().isBlank()
				? null : request.getDetails().trim());
		ProfileReport saved = reportRepository.save(report);
		ProfileReportDto dto = toPublicDto(saved);
		if (saved.isUrgent()) {
			adminAlertService.alertUrgentReport(dto);
		}
		return dto;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProfileReportDto> list(ReportStatus status) {
		List<ProfileReport> reports = status == null
				? reportRepository.findAllByOrderByCreatedAtDesc()
				: reportRepository.findByStatusOrderByCreatedAtAsc(status);
		return reports.stream()
				.sorted(Comparator.comparing(ProfileReport::isUrgent).reversed()
						.thenComparing(item -> item.getCreatedAt() == null ? Instant.MAX : item.getCreatedAt()))
				.map(this::toDto)
				.toList();
	}

	@Override
	@Transactional
	public ProfileReportDto review(Long id, ReportStatus status, boolean hideProfile, String note,
			String reviewedBy) {
		ProfileReport report = reportRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Report not found: " + id));

		report.setStatus(status);
		report.setReviewedBy(reviewedBy);
		report.setReviewedAt(Instant.now());

		if (hideProfile) {
			Profile profile = report.getProfile();
			moderationTakedownService.recordProfileTakedown(profile, note, note, reviewedBy);
			profile.setStatus(ProfileStatus.INACTIVE);
			profileRepository.save(profile);
		}

		String detail = status + (hideProfile ? " (profile hidden)" : "");
		if (note != null && !note.isBlank()) {
			detail += " - " + note.trim();
		}
		moderationAuditService.record(reviewedBy, "REPORT_REVIEW", "REPORT", String.valueOf(id), detail);

		return toDto(reportRepository.save(report));
	}

	private boolean isUrgentReason(String reason) {
		String normalized = Normalizer.normalize(reason, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT);
		return normalized.contains("menor")
				|| normalized.contains("underage")
				|| normalized.contains("minor")
				|| normalized.contains("child");
	}

	private String hashIp(String ip) {
		if (ip == null || ip.isBlank()) {
			return null;
		}
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest((ipSalt + ip).getBytes(StandardCharsets.UTF_8)));
		} catch (Exception exception) {
			return null;
		}
	}

	private ProfileReportDto toPublicDto(ProfileReport report) {
		ProfileReportDto dto = toDto(report);
		dto.setReporterEmail(null);
		return dto;
	}

	private ProfileReportDto toDto(ProfileReport report) {
		return ProfileReportDto.builder()
				.id(report.getId())
				.profileId(report.getProfile().getId())
				.adId(report.getAdId())
				.profileName(report.getProfile().getProfileName())
				.reporterEmail(report.getReporterEmail())
				.reason(report.getReason())
				.details(report.getDetails())
				.urgent(report.isUrgent())
				.ageMinutes(report.getCreatedAt() == null ? 0
						: Math.max(0, Duration.between(report.getCreatedAt(), Instant.now()).toMinutes()))
				.status(report.getStatus())
				.createdAt(report.getCreatedAt())
				.reviewedAt(report.getReviewedAt())
				.reviewedBy(report.getReviewedBy())
				.build();
	}
}
