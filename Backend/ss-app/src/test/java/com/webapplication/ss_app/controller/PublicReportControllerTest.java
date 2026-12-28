package com.webapplication.ss_app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.exception.TooManyAttemptsException;
import com.webapplication.ss_app.service.interfaz.ReportService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicReportControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ReportService reportService;

	private ProfileReportDto report() {
		return ProfileReportDto.builder().id(1L).profileId(1L).adId(55L).profileName("Sofia")
				.reason("Menor de edad").urgent(true).build();
	}

	@Test
	void createsPublicReportOnCanonicalListingRoute() throws Exception {
		when(reportService.createForAd(eq(55L), any(), any())).thenReturn(report());

		mockMvc.perform(post("/api/public/listings/55/report")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reason\":\"Menor de edad\",\"details\":\"Texto libre\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.urgent").value(true));
	}

	@Test
	void createsLegacyProfileReport() throws Exception {
		when(reportService.createForProfile(eq(1L), any(), any())).thenReturn(report());

		mockMvc.perform(post("/api/public/profiles/1/report")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reason\":\"Otro\"}"))
				.andExpect(status().isCreated());
	}

	@Test
	void rejectsBlankReasonWithBadRequest() throws Exception {
		mockMvc.perform(post("/api/public/listings/55/report")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reason\":\"   \"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void returnsTooManyRequestsWhenRateLimited() throws Exception {
		when(reportService.createForAd(eq(55L), any(), any()))
				.thenThrow(new TooManyAttemptsException("Demasiados reportes. Intenta de nuevo más tarde."));

		mockMvc.perform(post("/api/public/listings/55/report")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"reason\":\"Spam\"}"))
				.andExpect(status().isTooManyRequests());
	}
}
