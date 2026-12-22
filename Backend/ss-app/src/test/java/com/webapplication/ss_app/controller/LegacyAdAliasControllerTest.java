package com.webapplication.ss_app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.impl.AdService;
import com.webapplication.ss_app.service.impl.PublicAdService;
import com.webapplication.ss_app.service.impl.SiteConfigService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LegacyAdAliasControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdService adService;

	@MockitoBean
	private PublicAdService publicAdService;

	@MockitoBean
	private UserRepository userRepository;

	@MockitoBean
	private SubscriptionService subscriptionService;

	@MockitoBean
	private AdRepository adRepository;

	@MockitoBean
	private ProfileContactEventRepository contactEventRepository;

	@MockitoBean
	private SiteConfigService siteConfigService;

	@BeforeEach
	void setUp() {
		User user = new User();
		user.setEmail("member@test.com");
		Account account = new Account();
		account.setIdAccount(10L);
		user.setAccount(account);
		when(userRepository.findByEmail("member@test.com")).thenReturn(java.util.Optional.of(user));
		when(subscriptionService.getForAccount(account)).thenReturn(SubscriptionDto.builder()
				.planName("Free")
				.maxProfiles(3)
				.analytics(false)
				.build());
		when(adService.listForAccount("member@test.com")).thenReturn(List.of());

		PublicProfilePageDto emptyPage = new PublicProfilePageDto(List.of(), 0, 0, 0, 12);
		when(publicAdService.search(null, null, null, null, null, null, false, 0, 12))
				.thenReturn(emptyPage);
		when(publicAdService.getBySlug("aviso"))
				.thenReturn(PublicProfileDetailDto.builder().id(1L).slug("aviso").build());
	}

	@Test
	@WithMockUser(username = "member@test.com", roles = "USER")
	void legacyPanelAliasReturnsSameContractWithDeprecationHeader() throws Exception {
		mockMvc.perform(get("/api/panel/ads"))
				.andExpect(status().isOk())
				.andExpect(header().string("Deprecation", "true"))
				.andExpect(jsonPath("$.activeLimit").value(3))
				.andExpect(jsonPath("$.ads").isArray());

		mockMvc.perform(get("/api/panel/listings"))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("Deprecation"))
				.andExpect(jsonPath("$.activeLimit").value(3));
	}

	@Test
	void publicAliasReturnsSameContractWithDeprecationHeader() throws Exception {
		mockMvc.perform(get("/api/public/ads"))
				.andExpect(status().isOk())
				.andExpect(header().string("Deprecation", "true"))
				.andExpect(jsonPath("$.page").value(0));

		mockMvc.perform(get("/api/public/listings"))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("Deprecation"));

		mockMvc.perform(get("/api/public/ads/slug/aviso"))
				.andExpect(status().isOk())
				.andExpect(header().string("Deprecation", "true"))
				.andExpect(jsonPath("$.slug").value("aviso"));

		mockMvc.perform(get("/api/public/listings/slug/aviso"))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist("Deprecation"));
	}

	@Test
	void panelAliasStillRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/panel/ads"))
				.andExpect(status().isUnauthorized());
	}
}
