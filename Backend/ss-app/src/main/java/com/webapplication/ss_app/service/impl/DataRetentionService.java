package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.entity.VerificationDocument;
import com.webapplication.ss_app.repositories.interfaz.ProfileStatusAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.VerificationDocumentRepository;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Purga programada de datos históricos y documentos de verificación. Los plazos
 * son configurables para adaptarse a la política de retención de cada entorno.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataRetentionService {

	private final ProfileStatusAuditRepository statusAuditRepository;

	private final ProfileVerificationAuditRepository verificationAuditRepository;

	private final VerificationDocumentRepository verificationDocumentRepository;

	private final VerificationDocumentStorage verificationDocumentStorage;

	@Value("${app.retention.audit-days:365}")
	private long auditRetentionDays;

	@Value("${app.retention.verification-document-days:30}")
	private long verificationDocumentDays;

	@Scheduled(cron = "0 30 3 * * *")
	@Transactional
	public void purgeOldAudits() {
		Instant cutoff = Instant.now().minus(auditRetentionDays, ChronoUnit.DAYS);
		statusAuditRepository.deleteByChangedAtBefore(cutoff);
		verificationAuditRepository.deleteByChangedAtBefore(cutoff);
	}

	/**
	 * Borra los documentos de identidad cumplido el plazo de retención. Se borra
	 * primero el archivo y solo después la fila: si el almacenamiento falla, la
	 * fila se conserva para el siguiente intento.
	 */
	@Scheduled(cron = "0 0 4 * * *")
	@Transactional
	public void purgeVerificationDocuments() {
		List<VerificationDocument> expired = verificationDocumentRepository.findByPurgeAfterBefore(Instant.now());

		for (VerificationDocument document : expired) {
			try {
				verificationDocumentStorage.delete(document.getStorageKey());
				verificationDocumentRepository.delete(document);
			} catch (RuntimeException exception) {
				log.warn("Could not purge verification document {}: {}", document.getId(),
						exception.getMessage());
			}
		}
	}

	public long getVerificationDocumentDays() {
		return verificationDocumentDays;
	}
}
