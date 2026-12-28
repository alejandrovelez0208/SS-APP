package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.FunnelOverviewDto;
import com.webapplication.ss_app.entity.ProfileVerificationEvent;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationEventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Registra el embudo de verificacion y publicacion sin datos personales.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FunnelService {

	public static final String SIGNUP_STARTED = "signup_started";
	public static final String PROFILE_CREATED = "profile_created";
	public static final String AGE_CHECK_STARTED = "age_check_started";
	public static final String AGE_CHECK_PASSED = "age_check_passed";
	public static final String AGE_CHECK_ESCALATED = "age_check_escalated";
	public static final String PROFILE_PUBLISHED = "profile_published";
	public static final String PAID = "paid";

	private static final List<String> STEPS = List.of(SIGNUP_STARTED, PROFILE_CREATED, AGE_CHECK_STARTED,
			AGE_CHECK_PASSED, AGE_CHECK_ESCALATED, PROFILE_PUBLISHED, PAID);

	private final ProfileVerificationEventRepository eventRepository;

	@Autowired(required = false)
	private JdbcTemplate jdbcTemplate;

	@Autowired(required = false)
	private SiteConfigService siteConfigService;

	@Value("${app.funnel.alert-threshold:0.40}")
	private double alertThreshold;

	@Transactional
	public void record(String eventType, Long accountId, Long profileId) {
		if (accountId == null) {
			return;
		}
		ProfileVerificationEvent event = new ProfileVerificationEvent();
		event.setEventType(eventType);
		event.setAccountId(accountId);
		event.setProfileId(profileId);
		eventRepository.save(event);
	}

	@Transactional
	public void recordOnce(String eventType, Long accountId, Long profileId) {
		if (accountId == null || eventRepository.existsByEventTypeAndAccountId(eventType, accountId)) {
			return;
		}
		record(eventType, accountId, profileId);
	}

	@Transactional(readOnly = true)
	public FunnelOverviewDto overview(Integer days, String accountType, String zone) {
		boolean filtered = days != null || (accountType != null && !accountType.isBlank())
				|| (zone != null && !zone.isBlank());
		if (!filtered || jdbcTemplate == null) {
			return overview();
		}
		double threshold = siteConfigService == null ? alertThreshold
				: siteConfigService.doubleValue("funnel_alert_threshold", alertThreshold);
		List<FunnelOverviewDto.FunnelStepDto> steps = new ArrayList<>();
		long previous = 0;
		long signupStarted = 0;
		long profilePublished = 0;
		String type = accountType == null || accountType.isBlank() ? null : accountType.trim().toUpperCase();
		String zoneFilter = zone == null || zone.isBlank() ? null : zone.trim();
		for (String event : STEPS) {
			long accounts = countFiltered(event, days, type, zoneFilter);
			Double conversion = previous == 0 ? null : (double) accounts / previous;
			steps.add(FunnelOverviewDto.FunnelStepDto.builder().event(event).accounts(accounts)
					.conversionFromPrevious(conversion).build());
			if (SIGNUP_STARTED.equals(event)) {
				signupStarted = accounts;
			}
			if (PROFILE_PUBLISHED.equals(event)) {
				profilePublished = accounts;
			}
			previous = accounts;
		}
		double rate = signupStarted == 0 ? 0 : (double) profilePublished / signupStarted;
		return FunnelOverviewDto.builder().steps(steps).signupStarted(signupStarted)
				.profilePublished(profilePublished).signupToPublishedRate(rate)
				.alert(signupStarted > 0 && rate < threshold).alertThreshold(threshold)
				.periodDays(days).accountType(type).zone(zoneFilter)
				.generatedAt(Instant.now()).build();
	}

	private long countFiltered(String event, Integer days, String accountType, String zone) {
		StringBuilder sql = new StringBuilder("""
				SELECT COUNT(DISTINCT e.account_id) FROM profile_verification_event e
				JOIN account a ON a.id_account = e.account_id
				LEFT JOIN ad ad ON ad.profile_id = e.profile_id
				WHERE e.event_type = ?
				""");
		List<Object> params = new ArrayList<>();
		params.add(event);
		if (days != null && days > 0) {
			sql.append(" AND e.created_at >= ?");
			params.add(java.sql.Timestamp.from(Instant.now().minus(days, java.time.temporal.ChronoUnit.DAYS)));
		}
		if (accountType != null) {
			sql.append(" AND a.type = ?");
			params.add(accountType);
		}
		if (zone != null) {
			sql.append(" AND ad.zone_slug = ?");
			params.add(zone);
		}
		Long value = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
		return value == null ? 0 : value;
	}

	@Transactional(readOnly = true)
	public FunnelOverviewDto overview() {
		return overviewLegacy();
	}

	private FunnelOverviewDto overviewLegacy() {
		List<FunnelOverviewDto.FunnelStepDto> steps = new ArrayList<>();
		long previous = 0;
		long signupStarted = 0;
		long profilePublished = 0;

		for (String event : STEPS) {
			long accounts = eventRepository.countDistinctAccountsByEventType(event);
			Double conversion = previous == 0 ? null : (double) accounts / previous;
			steps.add(FunnelOverviewDto.FunnelStepDto.builder().event(event).accounts(accounts)
					.conversionFromPrevious(conversion).build());
			if (SIGNUP_STARTED.equals(event)) {
				signupStarted = accounts;
			}
			if (PROFILE_PUBLISHED.equals(event)) {
				profilePublished = accounts;
			}
			previous = accounts;
		}

		double rate = signupStarted == 0 ? 0 : (double) profilePublished / signupStarted;
		boolean alert = signupStarted > 0 && rate < alertThreshold;
		if (alert) {
			log.warn("Funnel alert: signup->published conversion is {}% (threshold {}%)",
					Math.round(rate * 100), Math.round(alertThreshold * 100));
		}

		return FunnelOverviewDto.builder().steps(steps).signupStarted(signupStarted)
				.profilePublished(profilePublished).signupToPublishedRate(rate).alert(alert)
				.alertThreshold(alertThreshold).generatedAt(Instant.now()).build();
	}
}
