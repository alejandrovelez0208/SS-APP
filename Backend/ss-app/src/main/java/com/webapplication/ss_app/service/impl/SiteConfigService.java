package com.webapplication.ss_app.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.BoostOptionDto;
import com.webapplication.ss_app.dtos.response.PublicSiteConfigDto;
import com.webapplication.ss_app.entity.AppSetting;
import com.webapplication.ss_app.entity.BoostOption;
import com.webapplication.ss_app.repositories.interfaz.AppSettingRepository;
import com.webapplication.ss_app.repositories.interfaz.BoostOptionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SiteConfigService {

	private final AppSettingRepository settingRepository;

	private final BoostOptionRepository boostOptionRepository;

	@Transactional(readOnly = true)
	public Map<String, String> getSettings() {
		Map<String, String> settings = new LinkedHashMap<>();
		for (AppSetting setting : settingRepository.findAllByOrderBySettingKeyAsc()) {
			settings.put(setting.getSettingKey(), setting.getSettingValue() == null ? "" : setting.getSettingValue());
		}
		return settings;
	}

	@Transactional(readOnly = true)
	public String value(String key) {
		return settingRepository.findById(key).map(AppSetting::getSettingValue).orElse(null);
	}

	public String valueOr(String key, String fallback) {
		String found = value(key);
		return found == null ? fallback : found;
	}

	public int intValue(String key, int fallback) {
		String raw = value(key);
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		try {
			return Integer.parseInt(raw.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	public long longValue(String key, long fallback) {
		String raw = value(key);
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		try {
			return Long.parseLong(raw.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	public double doubleValue(String key, double fallback) {
		String raw = value(key);
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		try {
			return Double.parseDouble(raw.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	public boolean boolValue(String key, boolean fallback) {
		String raw = value(key);
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		return Boolean.parseBoolean(raw.trim());
	}

	@Transactional(readOnly = true)
	public PublicSiteConfigDto getPublicConfig() {
		List<BoostOptionDto> options = boostOptionRepository.findByActiveTrueOrderBySortOrderAscDaysAsc().stream()
				.map(this::toBoostOptionDto).toList();
		return PublicSiteConfigDto.builder().settings(getSettings()).boostOptions(options).build();
	}

	@Transactional
	public Map<String, String> updateSettings(Map<String, String> updates) {
		if (updates != null) {
			for (Map.Entry<String, String> entry : updates.entrySet()) {
				String key = entry.getKey();
				if (key == null || key.isBlank()) {
					continue;
				}
				AppSetting setting = settingRepository.findById(key).orElseGet(() -> {
					AppSetting created = new AppSetting();
					created.setSettingKey(key.trim());
					return created;
				});
				setting.setSettingValue(entry.getValue() == null ? "" : entry.getValue());
				settingRepository.save(setting);
			}
		}
		return getSettings();
	}

	private BoostOptionDto toBoostOptionDto(BoostOption option) {
		return BoostOptionDto.builder().id(option.getId()).days(option.getDays()).credits(option.getCredits())
				.label(option.getLabel()).sortOrder(option.getSortOrder()).active(option.isActive()).build();
	}
}