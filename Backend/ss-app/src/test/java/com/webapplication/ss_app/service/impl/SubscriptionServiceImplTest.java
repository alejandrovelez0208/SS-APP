package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.dtos.response.PlanDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.AccountSubscription;
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.AccountSubscriptionRepository;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

	@Mock
	private AccountSubscriptionRepository subscriptionRepository;
	@Mock
	private AccountRepository accountRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private PlanRepository planRepository;

	@InjectMocks
	private SubscriptionServiceImpl service;

	@Test
	void planLimitsAndPricesComeFromTheDatabaseWithoutRedeploying() {
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("FREE"))
				.thenReturn(Optional.of(plan("FREE", "Free", 0, 3, 3, 0)));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("PRO"))
				.thenReturn(Optional.of(plan("PRO", "Pro", 75_000, 4, 12, 2)));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("AGENCY_3"))
				.thenReturn(Optional.of(plan("AGENCY_3", "Agency 3", 149_000, 6, 12, 4)));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("AGENCY_8"))
				.thenReturn(Optional.of(plan("AGENCY_8", "Agency 8", 299_000, 12, 12, 12)));

		List<PlanDto> plans = service.getPlans();

		PlanDto free = plans.stream().filter(p -> p.getCode() == PlanCode.INDEPENDENT_START).findFirst().orElseThrow();
		PlanDto pro = plans.stream().filter(p -> p.getCode() == PlanCode.INDEPENDENT_PRO).findFirst().orElseThrow();
		assertEquals(3, free.getMaxProfiles());
		assertEquals(75_000, pro.getMonthlyPriceCop());
		assertEquals(4, pro.getMaxProfiles());
		assertEquals(6, plans.stream().filter(p -> p.getCode() == PlanCode.AGENCY_3).findFirst().orElseThrow()
				.getMaxProfiles());
		assertEquals(12, plans.stream().filter(p -> p.getCode() == PlanCode.AGENCY_8).findFirst().orElseThrow()
				.getMaxProfiles());
	}

	@Test
	void accountSubscriptionUsesPlanRowLimits() {
		Account account = new Account();
		account.setIdAccount(10L);
		account.setType(AccountType.AGENCY);
		AccountSubscription subscription = new AccountSubscription();
		subscription.setAccount(account);
		subscription.setPlanCode(PlanCode.AGENCY_3);
		subscription.setStatus(SubscriptionStatus.ACTIVE);
		subscription.setStartsAt(Instant.now());

		when(subscriptionRepository.findByAccount_IdAccount(10L)).thenReturn(Optional.of(subscription));
		when(planRepository.findByCodeIgnoreCaseAndActiveTrue("AGENCY_3"))
				.thenReturn(Optional.of(plan("AGENCY_3", "Agency 3", 149_000, 8, 12, 4)));

		assertEquals(8, service.maxProfilesFor(account));
	}

	private Plan plan(String code, String name, long price, int maxProfiles, int maxPhotos, int boosts) {
		Plan plan = new Plan();
		plan.setCode(code);
		plan.setName(name);
		plan.setPriceCop(price);
		plan.setMaxProfiles(maxProfiles);
		plan.setMaxPhotos(maxPhotos);
		plan.setIncludedBoosts(boosts);
		plan.setActive(true);
		return plan;
	}
}
