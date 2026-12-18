package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.AccountSubscription;
import com.webapplication.ss_app.entity.GuaranteeRefund;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.repositories.interfaz.AccountSubscriptionRepository;
import com.webapplication.ss_app.repositories.interfaz.GuaranteeRefundRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

@ExtendWith(MockitoExtension.class)
class ContactGuaranteeServiceTest {

	@Mock
	private AccountSubscriptionRepository subscriptionRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private ProfileContactEventRepository contactEventRepository;

	@Mock
	private GuaranteeRefundRepository refundRepository;

	@Mock
	private CreditService creditService;

	@Mock
	private ModerationAuditService moderationAuditService;

	@Mock
	private SiteConfigService siteConfigService;

	private ContactGuaranteeService service;

	private AccountSubscription subscription;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new ContactGuaranteeService(subscriptionRepository, profileRepository, contactEventRepository,
				refundRepository, creditService, moderationAuditService, siteConfigService);
		when(siteConfigService.boolValue(eq("guarantee_enabled"), anyBoolean())).thenReturn(true);
		when(siteConfigService.longValue(eq("guarantee_min_contacts"), anyLong())).thenReturn(10L);
		when(siteConfigService.longValue(eq("guarantee_period_days"), anyLong())).thenReturn(30L);
		when(siteConfigService.intValue(eq("guarantee_credits"), anyInt())).thenReturn(3);
		ReflectionTestUtils.setField(service, "enabled", true);
		ReflectionTestUtils.setField(service, "minContacts", 10L);
		ReflectionTestUtils.setField(service, "periodDays", 30L);
		ReflectionTestUtils.setField(service, "refundCredits", 3);

		Account account = new Account();
		account.setIdAccount(10L);

		subscription = new AccountSubscription();
		subscription.setAccount(account);
		subscription.setPlanCode(PlanCode.INDEPENDENT_PRO);
		subscription.setStatus(SubscriptionStatus.ACTIVE);
		subscription.setStartsAt(Instant.now().minus(40, ChronoUnit.DAYS));

		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
	}

	@Test
	void refundsCreditsWhenContactsAreBelowTheMinimum() {
		when(subscriptionRepository.findByPlanCodeAndStatus(PlanCode.INDEPENDENT_PRO,
				SubscriptionStatus.ACTIVE)).thenReturn(List.of(subscription));
		when(profileRepository.findByAccountIdWithPhotos(10L)).thenReturn(List.of(profile));
		when(refundRepository.existsByProfileIdAndPeriodStart(eq(2L), any())).thenReturn(false);
		when(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtBetween(eq(2L), anyString(), any(),
				any())).thenReturn(3L);

		service.evaluate();

		verify(creditService).credit(10L, 3, "GUARANTEE", "profile:2");
		verify(refundRepository).save(any(GuaranteeRefund.class));
		verify(moderationAuditService).record("system", "GUARANTEE_REFUND", "PROFILE", "2", "3 contacts, 3 credits");
	}

	@Test
	void doesNotRefundWhenTheMinimumIsMet() {
		when(subscriptionRepository.findByPlanCodeAndStatus(PlanCode.INDEPENDENT_PRO,
				SubscriptionStatus.ACTIVE)).thenReturn(List.of(subscription));
		when(profileRepository.findByAccountIdWithPhotos(10L)).thenReturn(List.of(profile));
		when(refundRepository.existsByProfileIdAndPeriodStart(eq(2L), any())).thenReturn(false);
		when(contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtBetween(eq(2L), anyString(), any(),
				any())).thenReturn(12L);

		service.evaluate();

		verify(creditService, never()).credit(anyLong(), eq(3), anyString(), anyString());
		verify(refundRepository, never()).save(any());
	}

	@Test
	void doesNotEvaluatePeriodsThatAreNotComplete() {
		subscription.setStartsAt(Instant.now().minus(10, ChronoUnit.DAYS));
		when(subscriptionRepository.findByPlanCodeAndStatus(PlanCode.INDEPENDENT_PRO,
				SubscriptionStatus.ACTIVE)).thenReturn(List.of(subscription));

		service.evaluate();

		verify(profileRepository, never()).findByAccountIdWithPhotos(anyLong());
		assertEquals(0, subscription.getStartsAt().until(Instant.now(), ChronoUnit.DAYS) / 30);
	}
}
