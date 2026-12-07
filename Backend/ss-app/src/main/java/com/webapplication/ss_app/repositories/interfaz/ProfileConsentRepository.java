package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.ConsentStatus;
import com.webapplication.ss_app.entity.ProfileConsent;

public interface ProfileConsentRepository extends JpaRepository<ProfileConsent, Long> {

	Optional<ProfileConsent> findFirstByProfile_IdOrderByCreatedAtDesc(Long profileId);

	boolean existsByProfile_IdAndStatus(Long profileId, ConsentStatus status);
}
