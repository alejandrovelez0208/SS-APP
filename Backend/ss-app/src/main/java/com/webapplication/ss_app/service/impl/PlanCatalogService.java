package com.webapplication.ss_app.service.impl;

import java.util.Arrays;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.request.AdminPlanUpdateRequest;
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

	@Transactional(readOnly = true)
	public List<PublicPlanDto> listActiveFor(AccountType accountType) {
		if (accountType == null) {
			return listActive();
		}
		return listActive().stream()
				.filter(plan -> accountType.name().equalsIgnoreCase(plan.getAudience()))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PublicPlanDto> listAll() {
		return planRepository.findAll(Sort.by(Sort.Direction.ASC, "priceCop")).stream().map(this::toDto).toList();
	}

	@Transactional
	public PublicPlanDto update(String code, AdminPlanUpdateRequest request) {
		Plan plan = planRepository.findByCodeIgnoreCaseAndActiveTrue(code)
				.or(() -> planRepository.findAll().stream()
						.filter(item -> item.getCode().equalsIgnoreCase(code)).findFirst())
				.orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + code));

		if (request.getName() != null) {
			plan.setName(request.getName().trim());
		}
		if (request.getPriceCop() != null) {
			plan.setPriceCop(request.getPriceCop());
		}
		if (request.getMaxProfiles() != null) {
			plan.setMaxProfiles(request.getMaxProfiles());
		}
		if (request.getIncludedBoosts() != null) {
			plan.setIncludedBoosts(request.getIncludedBoosts());
		}
		if (request.getMaxPhotos() != null) {
			plan.setMaxPhotos(request.getMaxPhotos());
		}
		if (request.getAnalytics() != null) {
			plan.setAnalytics(request.getAnalytics());
		}
		if (request.getActive() != null) {
			plan.setActive(request.getActive());
		}
		if (request.getAudience() != null && !request.getAudience().isBlank()) {
			String audience = request.getAudience().trim().toUpperCase();
			if (!"INDEPENDENT".equals(audience) && !"AGENCY".equals(audience)) {
				throw new com.webapplication.ss_app.exception.BusinessRuleException(
						"La audiencia debe ser INDEPENDENT o AGENCY");
			}
			plan.setAudience(audience);
		}
		if (request.getFeatures() != null) {
			plan.setFeatures(request.getFeatures().trim());
		}
		if (request.getFeatured() != null) {
			plan.setFeatured(request.getFeatured());
		}
		if (request.getCtaLabel() != null) {
			plan.setCtaLabel(request.getCtaLabel().trim());
		}
		if (request.getCtaRoute() != null) {
			plan.setCtaRoute(request.getCtaRoute().trim());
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
				.benefits(splitBenefits(plan.getFeatures()))
				.featured(plan.isFeatured())
				.ctaLabel(plan.getCtaLabel())
				.ctaRoute(plan.getCtaRoute())
				.active(plan.isActive())
				.audience(plan.getAudience())
				.build();
	}

	private List<String> splitBenefits(String features) {
		if (features == null || features.isBlank()) {
			return List.of();
		}
		return Arrays.stream(features.split(",")).map(String::trim).filter(item -> !item.isBlank()).toList();
	}
}