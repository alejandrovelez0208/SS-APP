package com.webapplication.ss_app.repositories.interfaz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.webapplication.ss_app.entity.ModerationAudit;

public interface ModerationAuditRepository
		extends JpaRepository<ModerationAudit, Long>, JpaSpecificationExecutor<ModerationAudit> {
}
