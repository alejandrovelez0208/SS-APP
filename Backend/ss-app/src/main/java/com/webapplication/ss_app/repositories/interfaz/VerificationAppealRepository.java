package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.VerificationAppeal;

public interface VerificationAppealRepository extends JpaRepository<VerificationAppeal, Long> {

	Optional<VerificationAppeal> findFirstByRequestIdOrderByCreatedAtDesc(Long requestId);

	boolean existsByRequestIdAndStatus(Long requestId, String status);
}
