package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.repositories.interfaz.ProfileStatusAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationAuditRepository;

import lombok.RequiredArgsConstructor;

/**
 * Purga programada de datos históricos. Los plazos son configurables para
 * adaptarse a la política de retención de cada entorno.
 */
@Service
@RequiredArgsConstructor
public class DataRetentionService {

	private final ProfileStatusAuditRepository statusAuditRepository;

	private final ProfileVerificationAuditRepository verificationAuditRepository;

	@Value("${app.retention.audit-days:365}")
	private long auditRetentionDays;

	@Scheduled(cron = "0 30 3 * * *")
	@Transactional
	public void purgeOldAudits() {
		Instant cutoff = Instant.now().minus(auditRetentionDays, ChronoUnit.DAYS);
		statusAuditRepository.deleteByChangedAtBefore(cutoff);
		verificationAuditRepository.deleteByChangedAtBefore(cutoff);
	}
}
