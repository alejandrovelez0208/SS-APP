package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import com.webapplication.ss_app.exception.EmailDeliveryException;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

	@Mock
	private JavaMailSender mailSender;

	private EmailServiceImpl emailService;

	@BeforeEach
	void setUp() {
		emailService = new EmailServiceImpl(mailSender);
		ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:4200");
		ReflectionTestUtils.setField(emailService, "mailEnabled", true);
		ReflectionTestUtils.setField(emailService, "mailUsername", "");
		ReflectionTestUtils.setField(emailService, "configuredFrom", "");
	}

	@Test
	void logsInsteadOfFailingWhenSmtpIsNotConfigured() {
		assertDoesNotThrow(() -> emailService.sendVerificationEmail("user@example.com", "token-123"));
		verifyNoInteractions(mailSender);
	}

	@Test
	void sendsVerificationEmailFromTheSmtpUsername() {
		ReflectionTestUtils.setField(emailService, "mailUsername", "no-reply@ss-app.test");

		emailService.sendVerificationEmail("user@example.com", "token-123");

		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(captor.capture());

		SimpleMailMessage message = captor.getValue();
		assertTrue("no-reply@ss-app.test".equals(message.getFrom()));
		assertTrue("user@example.com".equals(message.getTo()[0]));
		assertTrue(message.getText().contains("http://localhost:4200/verify-email?token=token-123"));
	}

	@Test
	void prefersTheConfiguredFromAddress() {
		ReflectionTestUtils.setField(emailService, "mailUsername", "auth@ss-app.test");
		ReflectionTestUtils.setField(emailService, "configuredFrom", "hello@ss-app.test");

		emailService.sendPasswordResetEmail("user@example.com", "reset-123");

		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(captor.capture());
		assertTrue("hello@ss-app.test".equals(captor.getValue().getFrom()));
	}

	@Test
	void wrapsSmtpFailuresInEmailDeliveryException() {
		ReflectionTestUtils.setField(emailService, "mailUsername", "no-reply@ss-app.test");
		doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

		assertThrows(EmailDeliveryException.class,
				() -> emailService.sendVerificationEmail("user@example.com", "token-123"));

		verify(mailSender).send(any(SimpleMailMessage.class));
	}

	@Test
	void doesNotSendWhenMailIsDisabled() {
		ReflectionTestUtils.setField(emailService, "mailEnabled", false);
		ReflectionTestUtils.setField(emailService, "mailUsername", "no-reply@ss-app.test");

		assertDoesNotThrow(() -> emailService.sendVerificationEmail("user@example.com", "token-123"));
		verify(mailSender, never()).send(any(SimpleMailMessage.class));
	}
}
