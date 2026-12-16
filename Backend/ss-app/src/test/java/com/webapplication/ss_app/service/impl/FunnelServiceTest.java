package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.dtos.response.FunnelOverviewDto;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationEventRepository;

@ExtendWith(MockitoExtension.class)
class FunnelServiceTest {

	@Mock
	private ProfileVerificationEventRepository eventRepository;

	@InjectMocks
	private FunnelService service;

	@Test
	void calculatesConversionAndRaisesTheAlertBelowTheThreshold() {
		ReflectionTestUtils.setField(service, "alertThreshold", 0.40);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.SIGNUP_STARTED)).thenReturn(10L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.PROFILE_CREATED)).thenReturn(8L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.AGE_CHECK_STARTED)).thenReturn(6L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.AGE_CHECK_PASSED)).thenReturn(4L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.AGE_CHECK_ESCALATED)).thenReturn(2L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.PROFILE_PUBLISHED)).thenReturn(2L);
		when(eventRepository.countDistinctAccountsByEventType(FunnelService.PAID)).thenReturn(1L);

		FunnelOverviewDto overview = service.overview();

		assertEquals(7, overview.getSteps().size());
		assertEquals(10L, overview.getSignupStarted());
		assertEquals(2L, overview.getProfilePublished());
		assertEquals(0.2, overview.getSignupToPublishedRate(), 0.0001);
		assertTrue(overview.isAlert());
	}

	@Test
	void doesNotAlertWithoutSignups() {
		when(eventRepository.countDistinctAccountsByEventType(org.mockito.ArgumentMatchers.anyString())).thenReturn(0L);

		FunnelOverviewDto overview = service.overview();

		assertFalse(overview.isAlert());
	}
}
