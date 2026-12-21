package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;

@ExtendWith(MockitoExtension.class)
class PlanCatalogServiceTest {

	@Mock
	private PlanRepository planRepository;

	@InjectMocks
	private PlanCatalogService service;

	@Test
	void addsAudienceToPublicPlans() {
		when(planRepository.findByActiveTrueOrderByPriceCopAsc())
				.thenReturn(List.of(plan("FREE", 0), plan("PRO", 69000),
						plan("AGENCY_3", 149000), plan("AGENCY_8", 299000)));

		var plans = service.listActive();

		assertEquals("INDEPENDENT", plans.get(0).getAudience());
		assertEquals("INDEPENDENT", plans.get(1).getAudience());
		assertEquals("AGENCY", plans.get(2).getAudience());
		assertEquals("AGENCY", plans.get(3).getAudience());
	}

	@Test
	void filtersActivePlansByAccountType() {
		when(planRepository.findByActiveTrueOrderByPriceCopAsc())
				.thenReturn(List.of(plan("FREE", 0), plan("PRO", 69000),
						plan("AGENCY_3", 149000), plan("AGENCY_8", 299000)));

		var independent = service.listActiveFor(AccountType.INDEPENDENT);
		var agency = service.listActiveFor(AccountType.AGENCY);

		assertEquals(List.of("FREE", "PRO"), independent.stream().map(p -> p.getCode()).toList());
		assertEquals(List.of("AGENCY_3", "AGENCY_8"), agency.stream().map(p -> p.getCode()).toList());
		assertTrue(service.listActiveFor(null).size() == 4);
	}

	private Plan plan(String code, long price) {
		Plan plan = new Plan();
		plan.setCode(code);
		plan.setName(code);
		plan.setPriceCop(price);
		plan.setMaxProfiles(3);
		plan.setIncludedBoosts(0);
		plan.setMaxPhotos(3);
		plan.setActive(true);
		return plan;
	}
}
