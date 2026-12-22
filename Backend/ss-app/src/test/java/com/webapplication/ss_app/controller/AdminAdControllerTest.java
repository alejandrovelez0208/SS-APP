package com.webapplication.ss_app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.dtos.response.AdResponseDto;
import com.webapplication.ss_app.service.impl.AdService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAdControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdService adService;

	private AdResponseDto ad(Long id, String status) {
		return AdResponseDto.builder()
				.id(id)
				.title("Aviso en revision")
				.status(status)
				.build();
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void listsPendingReviewAdsForAdmin() throws Exception {
		when(adService.listByStatusForAdmin(AdStatus.PENDING_REVIEW))
				.thenReturn(List.of(ad(7L, "PENDING_REVIEW")));

		mockMvc.perform(get("/api/admin/listings").param("status", "PENDING_REVIEW"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(7))
				.andExpect(jsonPath("$[0].status").value("PENDING_REVIEW"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void approvesPendingAd() throws Exception {
		when(adService.approve(7L)).thenReturn(ad(7L, "ACTIVE"));

		mockMvc.perform(patch("/api/admin/listings/7/approve"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void rejectsPendingAdWithReason() throws Exception {
		AdResponseDto rejected = AdResponseDto.builder()
				.id(7L)
				.status("REJECTED")
				.moderationReason("Fotos borrosas")
				.build();
		when(adService.reject(7L, "Fotos borrosas")).thenReturn(rejected);

		mockMvc.perform(patch("/api/admin/listings/7/reject")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reason\":\"Fotos borrosas\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"))
				.andExpect(jsonPath("$.moderationReason").value("Fotos borrosas"));
	}

	@Test
	void rejectsAnonymousRequests() throws Exception {
		mockMvc.perform(get("/api/admin/listings"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "USER")
	void rejectsRegularUsers() throws Exception {
		mockMvc.perform(get("/api/admin/listings"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "MODERATOR")
	void rejectsModerators() throws Exception {
		mockMvc.perform(patch("/api/admin/listings/7/approve"))
				.andExpect(status().isForbidden());
	}
}
