package com.webapplication.ss_app.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.response.ZoneDto;
import com.webapplication.ss_app.service.impl.PublicAdService;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

@ExtendWith(MockitoExtension.class)
class SitemapControllerTest {

	@Mock
	private PublicProfileService publicProfileService;

	@Mock
	private PublicAdService publicAdService;

	@InjectMocks
	private SitemapController controller;

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(controller, "publicUrl", "https://example.test");
	}

	@Test
	void includesOnlyIndexableZones() {
		ZoneDto indexable = ZoneDto.builder().id(1L).slug("el-poblado").name("El Poblado")
				.city("Medellín").citySlug("medellin").profileCount(5).indexable(true).build();
		ZoneDto notIndexable = ZoneDto.builder().id(2L).slug("laureles-estadio").name("Laureles")
				.city("Medellín").citySlug("medellin").profileCount(4).indexable(false).build();
		when(publicProfileService.getActiveZones()).thenReturn(List.of(indexable, notIndexable));
		when(publicAdService.getSitemapEntries()).thenReturn(List.of());

		String xml = controller.sitemap().getBody();

		assertTrue(xml.contains("https://example.test/profiles"));
		assertTrue(xml.contains("https://example.test/medellin/el-poblado"));
		assertFalse(xml.contains("https://example.test/medellin/laureles-estadio"));
	}
}
