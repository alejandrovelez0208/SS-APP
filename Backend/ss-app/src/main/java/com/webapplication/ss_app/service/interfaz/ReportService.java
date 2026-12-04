package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.enums.ReportStatus;
import com.webapplication.ss_app.dtos.request.ProfileReportRequest;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;

public interface ReportService {

	ProfileReportDto create(Long profileId, String reporterEmail, ProfileReportRequest request);

	List<ProfileReportDto> list(ReportStatus status);

	ProfileReportDto review(Long id, ReportStatus status, boolean hideProfile, String reviewedBy);
}
