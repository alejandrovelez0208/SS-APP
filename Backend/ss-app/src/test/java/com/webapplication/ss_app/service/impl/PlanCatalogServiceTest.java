package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.request.AdminPlanUpdateRequest;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;

@ExtendWith(MockitoExtension.class)
class PlanCatalogServiceTest {

	@Mock
	private PlanRepository planRepository;

	@InjectMocks
	private PlanCatalogService service;

	@Test
	void exposesAudienceFromDatabaseColumn() {
		when(planRepository.findByActiveTrueOrderByPriceCopAsc())
				.thenReturn(List.of(plan("FREE", 0, "INDEPENDENT"), plan("PRO", 69000, "INDEPENDENT"),
						plan("AGENCY_3", 149000, "AGENCY"), plan("AGENCY_8", 299000, "AGENCY")));

		var plans = service.listActive();

		assertEquals("INDEPENDENT", plans.get(0).getAudience());
		assertEquals("INDEPENDENT", plans.get(1).getAudience());
		assertEquals("AGENCY", plans.get(2).getAudience());
		assertEquals("AGENCY", plans.get(3).getAudience());
	}

	@Test
	void filtersActivePlansByAccountTypeColumn() {
		when(planRepository.findByActiveTrueOrderByPriceCopAsc())
				.thenReturn(List.of(plan("FREE", 0, "INDEPENDENT"), plan("PRO", 69000, "INDEPENDENT"),
						plan("AGENCY_3", 149000, "AGENCY"), plan("AGENCY_8", 299000, "AGENCY")));

		var independent = service.listActiveFor(AccountType.INDEPENDENT);
		var agency = service.listActiveFor(AccountType.AGENCY);

		assertEquals(List.of("FREE", "PRO"), independent.stream().map(p -> p.getCode()).toList());
		assertEquals(List.of("AGENCY_3", "AGENCY_8"), agency.stream().map(p -> p.getCode()).toList());
		assertTrue(service.listActiveFor(null).size() == 4);
	}

	@Test
	void newPlanUsesStoredAudienceEvenWithNewCode() {
		Plan custom = plan("AGENCY_PLUS", 399000, "AGENCY");
		when(planRepository.findByActiveTrueOrderByPriceCopAsc()).thenReturn(List.of(custom));

		assertEquals("AGENCY", service.listActiveFor(AccountType.AGENCY).get(0).getAudience());
		assertTrue(service.listActiveFor(AccountType.INDEPENDENT).isEmpty());
	}

	@Test
	void adminCanMovePlanAudienceAndInvalidIsRejected() {
		Plan plan = plan("PRO", 69000, "INDEPENDENT");
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("PRO")).thenReturn(java.util.Optional.of(plan));
		when(planRepository.save(plan)).thenAnswer(invocation -> invocation.getArgument(0));
		AdminPlanUpdateRequest update = new AdminPlanUpdateRequest();
		update.setAudience("agency");

		var updated = service.update("PRO", update);
		assertEquals("AGENCY", updated.getAudience());

		AdminPlanUpdateRequest invalid = new AdminPlanUpdateRequest();
		invalid.setAudience("OTHER");
		assertThrows(BusinessRuleException.class, () -> service.update("PRO", invalid));
	}

	private Plan plan(String code, long price, String audience) {
		Plan plan = new Plan();
		plan.setCode(code);
		plan.setName(code);
		plan.setPriceCop(price);
		plan.setMaxProfiles(3);
		plan.setIncludedBoosts(0);
		plan.setMaxPhotos(3);
		plan.setActive(true);
		plan.setAudience(audience);
		return plan;
	}
}
