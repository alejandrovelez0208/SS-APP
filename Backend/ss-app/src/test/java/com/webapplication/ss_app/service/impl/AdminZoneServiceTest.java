package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.response.AdminZoneDto;
import com.webapplication.ss_app.entity.Zone;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;

@ExtendWith(MockitoExtension.class)
class AdminZoneServiceTest {

	@Mock
	private ZoneRepository zoneRepository;
	@Mock
	private AdRepository adRepository;

	@InjectMocks
	private AdminZoneService service;

	private Zone zone(Long id, String slug, boolean active) {
		Zone zone = new Zone();
		zone.setId(id);
		zone.setSlug(slug);
		zone.setName(slug);
		zone.setCity("Medellín");
		zone.setCitySlug("medellin");
		zone.setActive(active);
		return zone;
	}

	@Test
	void listsAllZonesWithPublicCounts() {
		when(zoneRepository.findAllByOrderByCityAscNameAsc())
				.thenReturn(List.of(zone(1L, "el-poblado", true), zone(2L, "laureles-estadio", false)));
		when(adRepository.countPublicByZoneSlug(any(), any(), any())).thenReturn(3L, 0L);

		List<AdminZoneDto> result = service.listAll();

		assertEquals(2, result.size());
		assertTrue(result.get(0).isActive());
		assertFalse(result.get(1).isActive());
		assertEquals(3L, result.get(0).getProfileCount());
	}

	@Test
	void hidesAndShowsZone() {
		Zone first = zone(1L, "el-poblado", true);
		Zone second = zone(2L, "laureles-estadio", true);
		when(zoneRepository.findById(2L)).thenReturn(Optional.of(second));
		when(zoneRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(first, second));

		AdminZoneDto hidden = service.setActive(2L, false);

		assertFalse(hidden.isActive());
		assertFalse(second.isActive());
		verify(zoneRepository).save(second);

		when(zoneRepository.findById(2L)).thenReturn(Optional.of(second));
		AdminZoneDto shown = service.setActive(2L, true);

		assertTrue(shown.isActive());
		assertTrue(second.isActive());
	}

	@Test
	void blocksHidingLastActiveZone() {
		Zone only = zone(1L, "el-poblado", true);
		when(zoneRepository.findById(1L)).thenReturn(Optional.of(only));
		when(zoneRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(only));

		assertThrows(BusinessRuleException.class, () -> service.setActive(1L, false));
	}

	@Test
	void unknownZoneThrowsNotFound() {
		when(zoneRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.setActive(99L, false));
	}
}
