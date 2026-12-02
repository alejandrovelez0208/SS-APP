package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.ProfileStatusAudit;

public interface ProfileStatusAuditRepository extends JpaRepository<ProfileStatusAudit, Long> {

	List<ProfileStatusAudit> findByProfile_IdOrderByChangedAtDesc(Long profileId);
}
