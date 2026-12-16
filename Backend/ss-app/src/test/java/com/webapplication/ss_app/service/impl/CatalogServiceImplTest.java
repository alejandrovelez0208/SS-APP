package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.request.CatalogCreateRequest;
import com.webapplication.ss_app.dtos.response.CatalogResponse;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.CatalogAlreadyExistsException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.CatalogRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;

@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {

	@Mock
	private CatalogRepository catalogRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private AdRepository adRepository;

	private CatalogServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new CatalogServiceImpl(catalogRepository, profileRepository, adRepository);
	}

	@Test
	void createsACatalogItemAndTrimsItsName() {
		CatalogCreateRequest request = new CatalogCreateRequest();
		request.setCatalogType(CatalogType.SERVICE);
		request.setName("  Dinner  ");

		when(catalogRepository.existsByCatalogTypeAndNameIgnoreCase(CatalogType.SERVICE, "Dinner"))
				.thenReturn(false);
		when(catalogRepository.save(any(Catalog.class))).thenAnswer((invocation) -> {
			Catalog catalog = invocation.getArgument(0);
			catalog.setId(5L);
			return catalog;
		});

		CatalogResponse response = service.createCatalog(request);

		assertEquals(5L, response.getId());
		assertEquals("Dinner", response.getName());
		assertTrue(response.getActive());
	}

	@Test
	void rejectsDuplicatedCatalogItems() {
		CatalogCreateRequest request = new CatalogCreateRequest();
		request.setCatalogType(CatalogType.SERVICE);
		request.setName("Dinner");
		when(catalogRepository.existsByCatalogTypeAndNameIgnoreCase(CatalogType.SERVICE, "Dinner")).thenReturn(true);

		assertThrows(CatalogAlreadyExistsException.class, () -> service.createCatalog(request));
	}

	@Test
	void updatesStatusAndRejectsUnknownItems() {
		Catalog catalog = new Catalog();
		catalog.setId(3L);
		catalog.setName("Dinner");
		catalog.setCatalogType(CatalogType.SERVICE);
		catalog.setActive(true);

		when(catalogRepository.findById(3L)).thenReturn(Optional.of(catalog));
		when(catalogRepository.save(catalog)).thenReturn(catalog);

		CatalogResponse response = service.updateStatus(3L, false);

		assertEquals(false, response.getActive());
		assertThrows(ResourceNotFoundException.class, () -> service.updateStatus(99L, true));
	}

	@Test
	void returnsACatalogPage() {
		Catalog catalog = new Catalog();
		catalog.setId(1L);
		catalog.setName("Dinner");
		catalog.setCatalogType(CatalogType.SERVICE);
		catalog.setActive(true);

		when(catalogRepository.findAll(any(Specification.class), any(PageRequest.class)))
				.thenReturn(new PageImpl<>(List.of(catalog), PageRequest.of(0, 10), 1));

		var page = service.getCatalogsPage(CatalogType.SERVICE, true, "din", 0, 10);

		assertEquals(1, page.getTotalElements());
		assertEquals("Dinner", page.getContent().get(0).getName());
	}

	@Test
	void refusesToDeleteCatalogItemsInUse() {
		Catalog catalog = new Catalog();
		catalog.setId(4L);
		when(catalogRepository.findById(4L)).thenReturn(Optional.of(catalog));
		when(adRepository.existsByServices_Id(4L)).thenReturn(true);

		assertThrows(BusinessRuleException.class, () -> service.deleteItem(4L));
	}

	@Test
	void deletesUnusedCatalogItems() {
		Catalog catalog = new Catalog();
		catalog.setId(6L);
		when(catalogRepository.findById(6L)).thenReturn(Optional.of(catalog));

		service.deleteItem(6L);

		verify(catalogRepository).delete(catalog);
	}
}
