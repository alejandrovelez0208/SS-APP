package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.request.DiditBalanceUpdateRequest;
import com.webapplication.ss_app.dtos.response.DiditBalanceDto;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiditCreditService {

	private final SiteConfigService siteConfigService;
	private final ModerationAuditService moderationAuditService;
	private final AdminAlertService adminAlertService;

	@Transactional(readOnly = true)
	public DiditBalanceDto status() {
		int threshold = siteConfigService.intValue("admin_alert_low_balance_checks", 5);
		Integer balance = parseBalance(siteConfigService.value("didit_balance_checks"));
		String expires = siteConfigService.valueOr("didit_credit_expires_at", "");
		boolean expiringSoon = false;
		if (expires != null && !expires.isBlank()) {
			try {
				LocalDate date = LocalDate.parse(expires.trim().substring(0, Math.min(10, expires.trim().length())));
				expiringSoon = !date.isAfter(LocalDate.now().plusDays(7));
			} catch (Exception ignored) {
				// formato libre administrado por el operador
			}
		}
		return DiditBalanceDto.builder()
				.balanceChecks(balance)
				.creditExpiresAt(expires)
				.lowBalanceThreshold(threshold)
				.lowBalance(balance != null && balance < threshold)
				.creditExpiringSoon(expiringSoon)
				.lastFailureAt(siteConfigService.valueOr("didit_last_failure_at", ""))
				.lastFailureMessage(siteConfigService.valueOr("didit_last_failure_message", ""))
				.updatedAt(Instant.now())
				.build();
	}

	@Transactional
	public DiditBalanceDto update(DiditBalanceUpdateRequest request, String actor) {
		Map<String, String> updates = new LinkedHashMap<>();
		updates.put("didit_balance_checks", request.getBalanceChecks() == null ? "" : String.valueOf(request.getBalanceChecks()));
		updates.put("didit_credit_expires_at", request.getCreditExpiresAt() == null ? "" : request.getCreditExpiresAt().trim());
		siteConfigService.updateSettings(updates);
		moderationAuditService.record(actor, "DIDIT_BALANCE_UPDATED", "DIDIT", "balance",
				"checks=" + request.getBalanceChecks() + ",expires=" + request.getCreditExpiresAt());
		DiditBalanceDto status = status();
		if (status.isLowBalance() || status.isCreditExpiringSoon()) {
			adminAlertService.alertLowDiditBalance(status);
		}
		return status;
	}

	@Transactional
	public void recordFailure(String message) {
		Map<String, String> updates = new LinkedHashMap<>();
		updates.put("didit_last_failure_at", Instant.now().toString());
		updates.put("didit_last_failure_message", message == null ? "" : message.trim());
		siteConfigService.updateSettings(updates);
		moderationAuditService.record("system", "DIDIT_SESSION_FAILED", "DIDIT", "session", message);
	}

	private Integer parseBalance(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return Integer.parseInt(raw.trim());
		} catch (NumberFormatException ignored) {
			return null;
		}
	}
}
