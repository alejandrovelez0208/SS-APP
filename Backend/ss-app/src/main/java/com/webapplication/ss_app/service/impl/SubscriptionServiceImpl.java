package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.dtos.response.PlanDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.AccountSubscription;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.AccountSubscriptionRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

	private final AccountSubscriptionRepository subscriptionRepository;

	private final AccountRepository accountRepository;

	private final UserRepository userRepository;

	@Override
	public List<PlanDto> getPlans() {
		return Arrays.stream(PlanCode.values()).map(this::toPlanDto).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public SubscriptionDto getMySubscription(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
		return getForAccount(user.getAccount());
	}

	@Override
	@Transactional(readOnly = true)
	public SubscriptionDto getForAccount(Account account) {
		if (account == null) {
			throw new ResourceNotFoundException("Account not found");
		}

		return subscriptionRepository.findByAccount_IdAccount(account.getIdAccount())
				.map(this::toSubscriptionDto)
				.orElseGet(() -> defaultSubscription(account));
	}

	@Override
	@Transactional(readOnly = true)
	public int maxProfilesFor(Account account) {
		return getForAccount(account).getMaxProfiles();
	}

	@Override
	@Transactional
	public SubscriptionDto assignPlan(Long accountId, PlanCode planCode, SubscriptionStatus status, Instant endsAt) {
		Account account = accountRepository.findById(accountId)
				.orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));

		if (!planCode.supports(account.getType())) {
			throw new com.webapplication.ss_app.exception.BusinessRuleException(
					"Plan " + planCode + " is not valid for account type " + account.getType());
		}

		AccountSubscription subscription = subscriptionRepository.findByAccount_IdAccount(accountId)
				.orElseGet(() -> {
					AccountSubscription created = new AccountSubscription();
					created.setAccount(account);
					created.setStartsAt(Instant.now());
					return created;
				});

		subscription.setPlanCode(planCode);
		subscription.setStatus(status == null ? SubscriptionStatus.ACTIVE : status);
		subscription.setEndsAt(endsAt);

		return toSubscriptionDto(subscriptionRepository.save(subscription));
	}

	private SubscriptionDto defaultSubscription(Account account) {
		PlanCode plan = defaultPlan(account.getType());
		return SubscriptionDto.builder()
				.planCode(plan)
				.planName(plan.getDisplayName())
				.status(SubscriptionStatus.TRIAL)
				.monthlyPriceCop(plan.getMonthlyPriceCop())
				.maxProfiles(plan.getMaxProfiles())
				.includedBoosts(plan.getIncludedBoosts())
				.startsAt(Instant.now())
				.build();
	}

	private SubscriptionDto toSubscriptionDto(AccountSubscription subscription) {
		PlanCode plan = subscription.getPlanCode();
		return SubscriptionDto.builder()
				.planCode(plan)
				.planName(plan.getDisplayName())
				.status(subscription.getStatus())
				.monthlyPriceCop(plan.getMonthlyPriceCop())
				.maxProfiles(plan.getMaxProfiles())
				.includedBoosts(plan.getIncludedBoosts())
				.startsAt(subscription.getStartsAt())
				.endsAt(subscription.getEndsAt())
				.build();
	}

	private PlanDto toPlanDto(PlanCode plan) {
		return PlanDto.builder()
				.code(plan)
				.name(plan.getDisplayName())
				.monthlyPriceCop(plan.getMonthlyPriceCop())
				.maxProfiles(plan.getMaxProfiles())
				.includedBoosts(plan.getIncludedBoosts())
				.build();
	}

	private PlanCode defaultPlan(AccountType accountType) {
		return accountType == AccountType.AGENCY ? PlanCode.AGENCY_3 : PlanCode.INDEPENDENT_START;
	}
}
