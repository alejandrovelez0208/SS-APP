package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.PublicPlanDto;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PlanCatalogService {

	private final PlanRepository planRepository;

	@Transactional(readOnly = true)
	public List<PublicPlanDto> listActive() {
		return planRepository.findByActiveTrueOrderByPriceCopAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public PublicPlanDto update(String code, Long priceCop, Boolean active) {
		Plan plan = planRepository.findByCodeIgnoreCaseAndActiveTrue(code)
				.or(() -> planRepository.findAll().stream()
						.filter(item -> item.getCode().equalsIgnoreCase(code)).findFirst())
				.orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + code));

		if (priceCop != null) {
			plan.setPriceCop(priceCop);
		}
		if (active != null) {
			plan.setActive(active);
		}
		return toDto(planRepository.save(plan));
	}

	private PublicPlanDto toDto(Plan plan) {
		return PublicPlanDto.builder()
				.code(plan.getCode())
				.name(plan.getName())
				.priceCop(plan.getPriceCop())
				.maxProfiles(plan.getMaxProfiles())
				.includedBoosts(plan.getIncludedBoosts())
				.maxPhotos(plan.getMaxPhotos())
				.analytics(plan.isAnalytics())
				.features(plan.getFeatures())
				.build();
	}
}
