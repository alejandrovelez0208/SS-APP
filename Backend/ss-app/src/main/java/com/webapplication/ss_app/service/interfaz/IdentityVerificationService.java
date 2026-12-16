package com.webapplication.ss_app.service.interfaz;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.IdentityDocumentType;
import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.dtos.response.VerificationAppealDto;
import com.webapplication.ss_app.dtos.response.VerificationDocumentContent;
import com.webapplication.ss_app.dtos.response.VerificationDto;
import com.webapplication.ss_app.dtos.response.VerificationOverviewDto;

public interface IdentityVerificationService {

	VerificationOverviewDto getMyOverview(String email);

	VerificationDto submitAccountVerification(String email, IdentityDocumentType documentType, LocalDate birthDate,
			MultipartFile documentFront, MultipartFile documentBack, MultipartFile selfie);

	VerificationDto submitProfileVerification(String email, Long profileId, String consentVersion,
			IdentityDocumentType documentType, LocalDate birthDate, MultipartFile documentFront,
			MultipartFile documentBack, MultipartFile selfie);

	void revokeConsent(String email, Long profileId);

	VerificationAppealDto submitAppeal(String email, Long requestId, String reason);

	Page<VerificationDto> listForAdmin(VerificationRequestStatus status, VerificationLevel level, Boolean escalated,
			String search, int page, int size);

	VerificationDto getForAdmin(Long id);

	VerificationDocumentContent downloadDocument(Long requestId, Long documentId);

	VerificationDto escalate(Long id, String reason, String escalatedBy);

	VerificationDto decide(Long id, VerificationRequestStatus status, String reason, String reviewedBy);
}
