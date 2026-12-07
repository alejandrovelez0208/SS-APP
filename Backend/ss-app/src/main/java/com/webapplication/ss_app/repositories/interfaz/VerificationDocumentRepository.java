package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.VerificationDocument;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, Long> {

	List<VerificationDocument> findByPurgeAfterBefore(Instant cutoff);
}
