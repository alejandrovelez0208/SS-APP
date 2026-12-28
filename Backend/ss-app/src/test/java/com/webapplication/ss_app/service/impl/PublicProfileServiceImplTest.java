package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.Zone;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;

@ExtendWith(MockitoExtension.class)
class PublicProfileServiceImplTest {

	@Mock
	private PublicAdService publicAdService;
	@Mock
	private AdRepository adRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private ZoneRepository zoneRepository;
	@Mock
	private SiteConfigService siteConfigService;

	@InjectMocks
	private PublicProfileServiceImpl service;

	@Test
	void activeZonesExposeIndexableFlagUsingThreshold() {
		Zone small = new Zone();
		small.setId(1L);
		small.setSlug("el-poblado");
		small.setName("El Poblado");
		small.setCity("Medellín");
		small.setCitySlug("medellin");
		small.setActive(true);
		Zone big = new Zone();
		big.setId(2L);
		big.setSlug("laureles-estadio");
		big.setName("Laureles - Estadio");
		big.setCity("Medellín");
		big.setCitySlug("medellin");
		big.setActive(true);
		when(zoneRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(small, big));
		when(siteConfigService.intValue("catalog_index_threshold", 5)).thenReturn(5);
		when(adRepository.countPublicByZoneSlug("el-poblado", AdStatus.ACTIVE, AccountStatus.ACTIVE))
				.thenReturn(4L);
		when(adRepository.countPublicByZoneSlug("laureles-estadio", AdStatus.ACTIVE, AccountStatus.ACTIVE))
				.thenReturn(5L);

		var zones = service.getActiveZones();

		assertEquals(2, zones.size());
		assertEquals(false, zones.get(0).isIndexable());
		assertEquals(true, zones.get(1).isIndexable());
	}

	@Test
	void delegatesPublicLookupToAdService() {
		PublicProfileDetailDto detail = PublicProfileDetailDto.builder().id(1L).slug("aviso").build();
		when(publicAdService.getCanonicalByProfileId(1L)).thenReturn(detail);

		assertEquals("aviso", service.getById(1L).getSlug());
	}

	@Test
	void unknownProfileThrowsNotFound() {
		when(publicAdService.getCanonicalByProfileId(99L))
				.thenThrow(new ResourceNotFoundException("Profile not found: 99"));

		assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
	}

	@Test
	void activatingAvailableNowUpdatesAdsOfTheProfile() {
		ReflectionTestUtils.setField(service, "availableNowTtlMinutes", 120L);
		Account account = new Account();
		account.setIdAccount(10L);
		account.setStatus(AccountStatus.ACTIVE);
		User owner = new User();
		owner.setEmail("owner@test.com");
		owner.setAccount(account);
		Profile profile = new Profile();
		profile.setId(1L);
		profile.setAccount(account);
		Ad ad = new Ad();
		ad.setId(5L);
		ad.setProfile(profile);
		ad.setStatus(AdStatus.ACTIVE);

		when(profileRepository.findByIdWithAccountAndPhotos(1L)).thenReturn(Optional.of(profile));
		when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(owner));
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(1L)).thenReturn(List.of(ad));

		var result = service.setAvailableNow("owner@test.com", 1L, true);

		assertTrue(result.isAvailableNow());
		assertNotNull(ad.getAvailableNowUntil());
		assertTrue(ad.getAvailableNowUntil().isAfter(Instant.now()));
		verify(adRepository).saveAll(any());
	}

	@Test
	void contactDelegatesToActiveAd() {
		Ad ad = new Ad();
		ad.setId(5L);
		when(adRepository.findFirstByProfile_IdAndStatus(1L, AdStatus.ACTIVE)).thenReturn(Optional.of(ad));
		when(publicAdService.recordContact(eq(5L), any(), any(), eq("WHATSAPP")))
				.thenReturn("https://wa.me/573000000000?text=hola");

		String target = service.recordContact(1L, "127.0.0.1", "test", "WHATSAPP");

		assertTrue(target.startsWith("https://wa.me/573000000000"));
	}
}
