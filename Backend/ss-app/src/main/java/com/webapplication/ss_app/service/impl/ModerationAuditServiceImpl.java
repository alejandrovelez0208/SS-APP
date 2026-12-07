package com.webapplication.ss_app.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.ModerationAuditDto;
import com.webapplication.ss_app.entity.ModerationAudit;
import com.webapplication.ss_app.repositories.interfaz.ModerationAuditRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ModerationAuditServiceImpl implements ModerationAuditService {

	private final ModerationAuditRepository repository;

	@Override
	@Transactional
	public void record(String actorEmail, String action, String targetType, String targetId, String details) {
		ModerationAudit audit = new ModerationAudit();
		audit.setActorEmail(actorEmail == null ? "system" : actorEmail);
		audit.setAction(action);
		audit.setTargetType(targetType);
		audit.setTargetId(targetId);
		audit.setDetails(details);
		repository.save(audit);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ModerationAuditDto> list(String action, String targetType, String actor, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);

		Specification<ModerationAudit> specification = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (action != null && !action.isBlank() && !"ALL".equalsIgnoreCase(action)) {
				predicates.add(cb.equal(root.get("action"), action));
			}
			if (targetType != null && !targetType.isBlank() && !"ALL".equalsIgnoreCase(targetType)) {
				predicates.add(cb.equal(root.get("targetType"), targetType));
			}
			if (actor != null && !actor.isBlank()) {
				predicates.add(cb.like(cb.lower(root.get("actorEmail")), "%" + actor.trim().toLowerCase() + "%"));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};

		return repository
				.findAll(specification,
						PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")))
				.map(this::toDto);
	}

	private ModerationAuditDto toDto(ModerationAudit audit) {
		return ModerationAuditDto.builder()
				.id(audit.getId())
				.actorEmail(audit.getActorEmail())
				.action(audit.getAction())
				.targetType(audit.getTargetType())
				.targetId(audit.getTargetId())
				.details(audit.getDetails())
				.createdAt(audit.getCreatedAt())
				.build();
	}
}
