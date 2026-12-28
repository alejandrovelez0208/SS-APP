package com.webapplication.ss_app.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.AdminTodayDto;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminOpsService {

	private final JdbcTemplate jdbcTemplate;

	private final SiteConfigService siteConfigService;

	@Transactional(readOnly = true)
	public AdminTodayDto today() {
		Map<String, Long> c = queueCounts();
		int pausedDays = siteConfigService.intValue("onboarding_paused_days", 14);
		List<AdminTodayDto.StuckAccountDto> stuck = new ArrayList<>();
		stuck.addAll(stuck("""
				SELECT a.id_account, a.user_name FROM account a
				WHERE NOT EXISTS (SELECT 1 FROM profile p WHERE p.account_id = a.id_account
				AND p.verification_level <> 'NONE')
				ORDER BY a.id_account DESC LIMIT 20
				""", "REGISTRO_SIN_VERIFICAR"));
		stuck.addAll(stuck("""
				SELECT DISTINCT a.id_account, a.user_name FROM account a
				JOIN profile p ON p.account_id = a.id_account
				WHERE p.verification_level <> 'NONE'
				AND NOT EXISTS (SELECT 1 FROM ad ad WHERE ad.profile_id = p.id AND ad.status = 'ACTIVE')
				ORDER BY a.id_account DESC LIMIT 20
				""", "VERIFICADO_SIN_PUBLICAR"));
		stuck.addAll(stuck("""
				SELECT DISTINCT a.id_account, a.user_name FROM account a
				JOIN profile p ON p.account_id = a.id_account
				JOIN ad ad ON ad.profile_id = p.id
				WHERE ad.status = 'PAUSED' AND ad.updated_at < CURRENT_TIMESTAMP - INTERVAL '%d' DAY
				ORDER BY a.id_account DESC LIMIT 20
				""".formatted(Math.max(1, pausedDays)), "PAUSADO_" + pausedDays + "_DIAS"));
		return AdminTodayDto.builder()
				.pendingOrders(c.getOrDefault("pendingOrders", 0L))
				.pendingReports(c.getOrDefault("pendingReports", 0L))
				.urgentReports(c.getOrDefault("urgentReports", 0L))
				.pendingPhotos(c.getOrDefault("pendingPhotos", 0L))
				.pendingVideos(c.getOrDefault("pendingVideos", 0L))
				.pendingVerifications(c.getOrDefault("pendingVerifications", 0L))
				.pendingListings(c.getOrDefault("pendingListings", 0L))
				.stuckAccounts(stuck.size())
				.stuck(stuck)
				.build();
	}

	@Transactional(readOnly = true)
	public Map<String, Long> queueCounts() {
		Map<String, Long> counts = new LinkedHashMap<>();
		counts.put("pendingOrders", count("SELECT COUNT(*) FROM payment_order WHERE status = 'PENDING'"));
		counts.put("pendingReports", count("SELECT COUNT(*) FROM profile_report WHERE status = 'PENDING'"));
		counts.put("urgentReports", count(
				"SELECT COUNT(*) FROM profile_report WHERE status = 'PENDING' AND urgent = TRUE"));
		counts.put("pendingPhotos", count("SELECT COUNT(*) FROM profile_photo WHERE moderation_status = 'PENDING'"));
		counts.put("pendingVideos", count("SELECT COUNT(*) FROM profile_video WHERE moderation_status = 'PENDING'"));
		counts.put("pendingVerifications",
				count("SELECT COUNT(*) FROM verification_request WHERE status = 'PENDING'"));
		counts.put("pendingListings", count("SELECT COUNT(*) FROM ad WHERE status = 'PENDING_REVIEW'"));
		return counts;
	}

	private long count(String sql) {
		try {
			Long value = jdbcTemplate.queryForObject(sql, Long.class);
			return value == null ? 0 : value;
		} catch (RuntimeException exception) {
			return 0;
		}
	}

	private List<AdminTodayDto.StuckAccountDto> stuck(String sql, String step) {
		try {
			return jdbcTemplate.query(sql, (rs, rowNum) -> AdminTodayDto.StuckAccountDto.builder()
					.accountId(rs.getLong(1))
					.userName(rs.getString(2))
					.lastStep(step)
					.build());
		} catch (RuntimeException exception) {
			return List.of();
		}
	}
}
