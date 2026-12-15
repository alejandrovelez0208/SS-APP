package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.AdminProfileDetailDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePageDto;
import com.webapplication.ss_app.dtos.response.AdminProfileStatusAuditDto;
import com.webapplication.ss_app.dtos.response.AdminProfileSummaryDto;
import com.webapplication.ss_app.dtos.response.AdminProfileVerificationAuditDto;

public interface AdminProfileService {

	List<AdminProfileSummaryDto> getAllProfiles(String search, AccountType accountType, ProfileStatus status,
			VerificationStatus verificationStatus);

	AdminProfilePageDto getProfilesPage(String search, AccountType accountType, ProfileStatus status,
			VerificationStatus verificationStatus, int page, int size);

	AdminProfileDetailDto getById(Long id);

	List<AdminProfileStatusAuditDto> getStatusHistory(Long id);

	AdminProfileSummaryDto updateStatus(Long id, ProfileStatus status, String reason, String changedBy);

	AdminProfileSummaryDto updateVerification(Long id, VerificationStatus status, String reason, String changedBy);

	AdminProfileSummaryDto updatePhotosVerification(Long id, boolean verified, String changedBy);

	List<AdminProfileVerificationAuditDto> getVerificationHistory(Long id);
}
