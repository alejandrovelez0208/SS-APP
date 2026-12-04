package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.ProfileVerificationAudit;

public interface ProfileVerificationAuditRepository extends JpaRepository<ProfileVerificationAudit, Long> {

	List<ProfileVerificationAudit> findByProfile_IdOrderByChangedAtDesc(Long profileId);

	void deleteByProfile_IdIn(Collection<Long> profileIds);

	void deleteByChangedAtBefore(Instant cutoff);
}
