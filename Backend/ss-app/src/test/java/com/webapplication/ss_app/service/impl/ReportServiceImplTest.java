package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.ProfileReportRequest;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileReport;
import com.webapplication.ss_app.exception.TooManyAttemptsException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileReportRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

	@Mock
	private ProfileReportRepository reportRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdRepository adRepository;
	@Mock
	private SiteConfigService siteConfigService;
	@Mock
	private ModerationAuditService moderationAuditService;
	@Mock
	private AdminAlertService adminAlertService;
	@Mock
	private ModerationTakedownService moderationTakedownService;

	@InjectMocks
	private ReportServiceImpl service;

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(service, "ipSalt", "salt");
		ReflectionTestUtils.setField(service, "reportRateLimit", 10L);
	}

	private Ad activeAd() {
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setProfileName("Sofia");
		profile.setStatus(ProfileStatus.ACTIVE);
		Ad ad = new Ad();
		ad.setId(55L);
		ad.setProfile(profile);
		ad.setStatus(AdStatus.ACTIVE);
		return ad;
	}

	private ProfileReportRequest request(String reason, String details) {
		ProfileReportRequest request = new ProfileReportRequest();
		request.setReason(reason);
		request.setDetails(details);
		return request;
	}

	@Test
	void createsUrgentPublicReportForAdWithoutExposingReporterData() {
		when(adRepository.findByIdWithDetails(55L)).thenReturn(Optional.of(activeAd()));
		when(siteConfigService.longValue("reports_rate_limit_per_hour", 10L)).thenReturn(10L);
		when(reportRepository.countByReporterIpHashAndCreatedAtAfter(anyString(), any())).thenReturn(0L);
		when(reportRepository.save(any(ProfileReport.class))).thenAnswer(invocation -> {
			ProfileReport report = invocation.getArgument(0);
			report.setId(7L);
			return report;
		});

		var response = service.createForAd(55L, request("Menor de edad", "Texto libre"), "10.0.0.1");

		assertEquals(7L, response.getId());
		assertEquals(55L, response.getAdId());
		assertTrue(response.isUrgent());
		assertNull(response.getReporterEmail());
		assertEquals("Menor de edad", response.getReason());
		assertEquals("Texto libre", response.getDetails());
		ArgumentCaptor<ProfileReport> saved = ArgumentCaptor.forClass(ProfileReport.class);
		verify(reportRepository).save(saved.capture());
		assertFalse(saved.getValue().getReporterIpHash().contains("10.0.0.1"));
	}

	@Test
	void blocksExcessiveReportsByIpHash() {
		when(adRepository.findByIdWithDetails(55L)).thenReturn(Optional.of(activeAd()));
		when(siteConfigService.longValue("reports_rate_limit_per_hour", 10L)).thenReturn(2L);
		when(reportRepository.countByReporterIpHashAndCreatedAtAfter(anyString(), any())).thenReturn(2L);

		assertThrows(TooManyAttemptsException.class,
				() -> service.createForAd(55L, request("Spam", null), "10.0.0.1"));
	}

	@Test
	void legacyProfileReportKeepsNullableAdId() {
		Profile profile = activeAd().getProfile();
		when(profileRepository.findById(1L)).thenReturn(Optional.of(profile));
		when(siteConfigService.longValue("reports_rate_limit_per_hour", 10L)).thenReturn(10L);
		when(reportRepository.countByReporterIpHashAndCreatedAtAfter(anyString(), any())).thenReturn(0L);
		when(reportRepository.save(any(ProfileReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var response = service.createForProfile(1L, request("Otro", null), "10.0.0.1");

		assertNull(response.getAdId());
		assertFalse(response.isUrgent());
		assertNull(response.getReporterEmail());
	}

	@Test
	void reviewHidingProfileRecordsAuditWithNote() {
		Profile profile = activeAd().getProfile();
		ProfileReport report = new ProfileReport();
		report.setId(9L);
		report.setProfile(profile);
		report.setReason("Menor de edad");
		report.setUrgent(true);
		when(reportRepository.findById(9L)).thenReturn(Optional.of(report));
		when(reportRepository.save(any(ProfileReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var response = service.review(9L, com.webapplication.ss_app.dtos.enums.ReportStatus.REVIEWED,
				true, "Perfil ocultado por revisión", "admin@test.com");

		assertEquals(ProfileStatus.INACTIVE, profile.getStatus());
		assertEquals("REVIEWED", response.getStatus().name());
		verify(moderationAuditService).record(eq("admin@test.com"), eq("REPORT_REVIEW"), eq("REPORT"),
				eq("9"), org.mockito.ArgumentMatchers.contains("Perfil ocultado por revisión"));
	}
}
