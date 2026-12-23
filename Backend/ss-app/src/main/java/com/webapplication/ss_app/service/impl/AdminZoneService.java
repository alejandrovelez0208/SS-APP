package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.response.AdminZoneDto;
import com.webapplication.ss_app.entity.Zone;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminZoneService {

	private final ZoneRepository zoneRepository;

	private final AdRepository adRepository;

	@Transactional(readOnly = true)
	public List<AdminZoneDto> listAll() {
		return zoneRepository.findAllByOrderByCityAscNameAsc().stream().map(this::toDto).toList();
	}

	@Transactional
	public AdminZoneDto setActive(Long id, boolean active) {
		Zone zone = zoneRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Zona no encontrada: " + id));
		if (!active && zone.isActive()) {
			long otherActive = zoneRepository.findByActiveTrueOrderByNameAsc().stream()
					.filter(item -> !item.getId().equals(id))
					.count();
			if (otherActive == 0) {
				throw new BusinessRuleException("Debe quedar al menos una zona visible en el sitio");
			}
		}
		zone.setActive(active);
		zoneRepository.save(zone);
		return toDto(zone);
	}

	private AdminZoneDto toDto(Zone zone) {
		return AdminZoneDto.builder()
				.id(zone.getId())
				.slug(zone.getSlug())
				.name(zone.getName())
				.city(zone.getCity())
				.citySlug(zone.getCitySlug())
				.active(zone.isActive())
				.seoTitle(zone.getSeoTitle())
				.seoDescription(zone.getSeoDescription())
				.introText(zone.getIntroText())
				.profileCount(adRepository.countPublicByZoneSlug(zone.getSlug(), AdStatus.ACTIVE,
						AccountStatus.ACTIVE))
				.build();
	}
}
