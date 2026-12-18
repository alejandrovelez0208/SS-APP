package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

	@Mock
	private EmailOutboxService outboxService;

	@Mock
	private SiteConfigService siteConfigService;

	private EmailServiceImpl emailService;

	@BeforeEach
	void setUp() {
		emailService = new EmailServiceImpl(outboxService, siteConfigService);
		when(siteConfigService.valueOr("brand_name", "")).thenReturn("SweetScort");
		ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:4200");
	}

	@Test
	void enqueuesVerificationEmailWithTheLink() {
		emailService.sendVerificationEmail("user@example.com", "token-123");

		ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
		verify(outboxService).enqueue(eq("user@example.com"), eq("SweetScort - Verify your email"), body.capture());
		assertTrue(body.getValue().contains("http://localhost:4200/verify-email?token=token-123"));
	}

	@Test
	void enqueuesPasswordResetEmailWithTheLink() {
		emailService.sendPasswordResetEmail("user@example.com", "reset-123");

		ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
		verify(outboxService).enqueue(eq("user@example.com"), eq("SweetScort - Password Reset"), body.capture());
		assertTrue(body.getValue().contains("http://localhost:4200/reset-password?token=reset-123"));
	}
}
