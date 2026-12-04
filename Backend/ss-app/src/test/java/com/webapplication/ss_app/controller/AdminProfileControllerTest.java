package com.webapplication.ss_app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.AdminProfileOverviewDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePageDto;
import com.webapplication.ss_app.dtos.response.AdminProfileSummaryDto;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.service.interfaz.AdminProfileService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProfileControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminProfileService adminProfileService;

	@Test
	@WithMockUser(roles = "ADMIN")
	void returnsThePaginatedProfileListForAdmins() throws Exception {
		AdminProfileSummaryDto summary = new AdminProfileSummaryDto();
		summary.setId(1L);
		summary.setProfileName("Ava");
		summary.setStatus(ProfileStatus.ACTIVE);
		summary.setVerificationStatus(VerificationStatus.VERIFIED);

		AdminProfilePageDto page = new AdminProfilePageDto(List.of(summary), 1, 1, 0, 10,
				new AdminProfileOverviewDto(1, 1, 0, 0, 0));
		when(adminProfileService.getProfilesPage(any(), any(), any(), any(), eq(0), eq(10))).thenReturn(page);

		mockMvc.perform(get("/api/admin/profiles/page"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].profileName").value("Ava"))
				.andExpect(jsonPath("$.totalElements").value(1));
	}

	@Test
	@WithMockUser(roles = "USER")
	void rejectsNonAdminUsers() throws Exception {
		mockMvc.perform(get("/api/admin/profiles/page"))
				.andExpect(status().isForbidden());
	}

	@Test
	void rejectsAnonymousRequests() throws Exception {
		mockMvc.perform(get("/api/admin/profiles/page"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void returnsNotFoundForUnknownProfiles() throws Exception {
		when(adminProfileService.getById(99L)).thenThrow(new ResourceNotFoundException("Profile not found: 99"));

		mockMvc.perform(get("/api/admin/profiles/99"))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "admin@test.com", roles = "ADMIN")
	void updatesTheProfileStatus() throws Exception {
		AdminProfileSummaryDto summary = new AdminProfileSummaryDto();
		summary.setId(1L);
		summary.setStatus(ProfileStatus.PAUSED);
		when(adminProfileService.updateStatus(1L, ProfileStatus.PAUSED, null, "admin@test.com")).thenReturn(summary);

		mockMvc.perform(patch("/api/admin/profiles/1/status")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"PAUSED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAUSED"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void rejectsAStatusRequestWithoutStatus() throws Exception {
		mockMvc.perform(patch("/api/admin/profiles/1/status")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest());
	}
}
