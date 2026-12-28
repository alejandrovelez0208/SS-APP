package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.entity.ProfileReport;

public interface ProfileReportRepository extends JpaRepository<ProfileReport, Long> {

	List<ProfileReport> findByStatusOrderByCreatedAtAsc(ReportStatus status);

	List<ProfileReport> findAllByOrderByCreatedAtDesc();

	long countByProfile_IdAndStatusAndCreatedAtAfter(Long profileId, ReportStatus status, Instant after);

	long countByReporterIpHashAndCreatedAtAfter(String reporterIpHash, Instant after);
}
