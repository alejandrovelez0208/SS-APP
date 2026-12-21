package com.webapplication.ss_app.service.impl;

import java.time.Instant;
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
import com.webapplication.ss_app.entity.Plan;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.AccountSubscriptionRepository;
import com.webapplication.ss_app.repositories.interfaz.PlanRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

	private final AccountSubscriptionRepository subscriptionRepository;

	private final AccountRepository accountRepository;

	private final UserRepository userRepository;

	private final PlanRepository planRepository;

	private record PlanValues(String name, long priceCop, int maxProfiles, int includedBoosts,
			boolean analytics) {
	}

	@Override
	@Transactional(readOnly = true)
	public List<PlanDto> getPlans() {
		return planRepository.findByActiveTrueOrderByPriceCopAsc().stream()
				.map(this::toPlanDto)
				.filter(java.util.Objects::nonNull)
				.toList();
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
		PlanValues values = valuesFor(plan);
		return SubscriptionDto.builder()
				.planCode(plan)
				.planName(values.name())
				.status(SubscriptionStatus.TRIAL)
				.monthlyPriceCop(values.priceCop())
				.maxProfiles(values.maxProfiles())
				.includedBoosts(values.includedBoosts())
				.analytics(values.analytics())
				.startsAt(Instant.now())
				.build();
	}

	private SubscriptionDto toSubscriptionDto(AccountSubscription subscription) {
		PlanCode plan = subscription.getPlanCode();
		PlanValues values = valuesFor(plan);
		return SubscriptionDto.builder()
				.planCode(plan)
				.planName(values.name())
				.status(subscription.getStatus())
				.monthlyPriceCop(values.priceCop())
				.maxProfiles(values.maxProfiles())
				.includedBoosts(values.includedBoosts())
				.analytics(values.analytics())
				.startsAt(subscription.getStartsAt())
				.endsAt(subscription.getEndsAt())
				.build();
	}

	private PlanDto toPlanDto(Plan plan) {
		PlanCode code = fromTableCode(plan.getCode());
		if (code == null) {
			return null;
		}
		return PlanDto.builder()
				.code(code)
				.name(plan.getName())
				.monthlyPriceCop(plan.getPriceCop())
				.maxProfiles(plan.getMaxProfiles())
				.includedBoosts(plan.getIncludedBoosts())
				.build();
	}

	/**
	 * Lee los valores desde la tabla `plan`; no hay fallbacks en codigo.
	 */
	private PlanValues valuesFor(PlanCode plan) {
		String code = tableCode(plan);
		return planRepository.findByCodeIgnoreCaseAndActiveTrue(code)
				.map(this::toValues)
				.orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + code));
	}

	private PlanValues toValues(Plan plan) {
		return new PlanValues(plan.getName(), plan.getPriceCop(), plan.getMaxProfiles(),
				plan.getIncludedBoosts(), plan.isAnalytics());
	}

	private String tableCode(PlanCode plan) {
		return switch (plan) {
			case INDEPENDENT_START -> "FREE";
			case INDEPENDENT_PRO -> "PRO";
			case AGENCY_3 -> "AGENCY_3";
			case AGENCY_8 -> "AGENCY_8";
		};
	}

	private PlanCode fromTableCode(String code) {
		if (code == null) {
			return null;
		}
		return switch (code.trim().toUpperCase()) {
			case "FREE" -> PlanCode.INDEPENDENT_START;
			case "PRO" -> PlanCode.INDEPENDENT_PRO;
			case "AGENCY_3" -> PlanCode.AGENCY_3;
			case "AGENCY_8" -> PlanCode.AGENCY_8;
			default -> null;
		};
	}

	private PlanCode defaultPlan(AccountType accountType) {
		return accountType == AccountType.AGENCY ? PlanCode.AGENCY_3 : PlanCode.INDEPENDENT_START;
	}
}