package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.entity.AccountSubscription;
import com.webapplication.ss_app.entity.GuaranteeRefund;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.repositories.interfaz.AccountSubscriptionRepository;
import com.webapplication.ss_app.repositories.interfaz.GuaranteeRefundRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Garantía de contactos: si un perfil Pro no recibe el mínimo de clics en un
 * periodo de 30 días, se le devuelven créditos.
 *
 * <p>
 * Se evalúa una sola vez por periodo y perfil, usando `guarantee_refund` como
 * registro idempotente.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContactGuaranteeService {

	private static final String CONTACT_CLICK = "CONTACT_CLICK";

	private final AccountSubscriptionRepository subscriptionRepository;

	private final ProfileRepository profileRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final GuaranteeRefundRepository refundRepository;

	private final CreditService creditService;

	private final ModerationAuditService moderationAuditService;

	private final SiteConfigService siteConfigService;

	@Value("${app.guarantee.enabled:true}")
	private boolean enabled;

	@Value("${app.guarantee.min-contacts:10}")
	private long minContacts;

	@Value("${app.guarantee.period-days:30}")
	private long periodDays;

	@Value("${app.guarantee.credits:3}")
	private int refundCredits;

	@Scheduled(cron = "0 30 5 * * *")
	@Transactional
	public void evaluate() {
		if (!siteConfigService.boolValue("guarantee_enabled", enabled)) {
			return;
		}
		long minContactsValue = siteConfigService.longValue("guarantee_min_contacts", minContacts);
		long periodDaysValue = siteConfigService.longValue("guarantee_period_days", periodDays);
		int refundCreditsValue = siteConfigService.intValue("guarantee_credits", refundCredits);

		Instant now = Instant.now();
		List<AccountSubscription> subscriptions = subscriptionRepository
				.findByPlanCodeAndStatus(PlanCode.INDEPENDENT_PRO, SubscriptionStatus.ACTIVE);

		for (AccountSubscription subscription : subscriptions) {
			if (subscription.getEndsAt() != null && subscription.getEndsAt().isBefore(now)) {
				continue;
			}
			Instant periodStart = latestCompletedPeriodStart(subscription.getStartsAt(), now, periodDaysValue);
			if (periodStart == null) {
				continue;
			}
			Instant periodEnd = periodStart.plus(periodDaysValue, ChronoUnit.DAYS);
			LocalDate startDate = periodStart.atZone(ZoneOffset.UTC).toLocalDate();
			LocalDate endDate = periodEnd.atZone(ZoneOffset.UTC).toLocalDate();
			Long accountId = subscription.getAccount().getIdAccount();

			for (Profile profile : profileRepository.findByAccountIdWithPhotos(accountId)) {
				if (refundRepository.existsByProfileIdAndPeriodStart(profile.getId(), startDate)) {
					continue;
				}

				long contacts = contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtBetween(
						profile.getId(), CONTACT_CLICK, periodStart, periodEnd);
				if (contacts >= minContactsValue) {
					continue;
				}

				creditService.credit(accountId, refundCreditsValue, "GUARANTEE", "profile:" + profile.getId());

				GuaranteeRefund refund = new GuaranteeRefund();
				refund.setProfileId(profile.getId());
				refund.setAccountId(accountId);
				refund.setPeriodStart(startDate);
				refund.setPeriodEnd(endDate);
				refund.setContacts((int) contacts);
				refund.setCredits(refundCreditsValue);
				refundRepository.save(refund);

				moderationAuditService.record("system", "GUARANTEE_REFUND", "PROFILE",
						String.valueOf(profile.getId()), contacts + " contacts, " + refundCreditsValue + " credits");

				log.info("Guarantee refund for profile {}: {} contacts, {} credits", profile.getId(),
						contacts, refundCreditsValue);
			}
		}
	}

	private Instant latestCompletedPeriodStart(Instant start, Instant now, long periodDaysValue) {
		if (start == null) {
			return null;
		}
		long days = ChronoUnit.DAYS.between(start, now);
		long completed = days / periodDaysValue;
		if (completed < 1) {
			return null;
		}
		return start.plus((completed - 1) * periodDaysValue, ChronoUnit.DAYS);
	}
}
