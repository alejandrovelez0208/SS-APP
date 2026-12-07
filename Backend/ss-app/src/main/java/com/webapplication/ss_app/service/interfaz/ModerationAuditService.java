package com.webapplication.ss_app.service.interfaz;

import org.springframework.data.domain.Page;

import com.webapplication.ss_app.dtos.response.ModerationAuditDto;

public interface ModerationAuditService {

	void record(String actorEmail, String action, String targetType, String targetId, String details);

	Page<ModerationAuditDto> list(String action, String targetType, String actor, int page, int size);
}
