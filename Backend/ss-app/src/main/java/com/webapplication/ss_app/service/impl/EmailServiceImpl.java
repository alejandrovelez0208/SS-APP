package com.webapplication.ss_app.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.webapplication.ss_app.exception.EmailDeliveryException;
import com.webapplication.ss_app.service.interfaz.EmailService;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

	private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

	private static final String DEFAULT_FROM = "no-reply@ss-app.local";

	private final JavaMailSender mailSender;

	@Value("${app.frontend.url:http://localhost:4200}")
	private String frontendUrl;

	@Value("${spring.mail.username:}")
	private String mailUsername;

	@Value("${app.mail.from:}")
	private String configuredFrom;

	@Value("${app.mail.enabled:true}")
	private boolean mailEnabled;

	@PostConstruct
	void logMailConfiguration() {
		if (isSmtpReady()) {
			logger.info("SMTP enabled. Emails will be sent as {}", resolveFrom());
		} else {
			logger.warn("SMTP is not configured (MAIL_USERNAME empty or MAIL_ENABLED=false). "
					+ "Emails will be written to the log instead of being sent.");
		}
	}

	@Override
	public void sendVerificationEmail(String toEmail, String token) {
		String verificationLink = frontendUrl + "/verify-email?token=" + token;

		String emailBody = "Welcome to SweetScort!\n\n"
				+ "Thank you for registering. Please verify your email address by clicking the link below:\n\n"
				+ verificationLink + "\n\n" + "This link will expire in 24 hours.\n\n"
				+ "If you didn't create this account, please ignore this email.\n\n" + "Best regards,\n"
				+ "SweetScort Team";

		deliver(toEmail, "SweetScort - Verify your email", emailBody, verificationLink, "Verification");
	}

	@Override
	public void sendPasswordResetEmail(String toEmail, String token) {
		String resetLink = frontendUrl + "/reset-password?token=" + token;

		String emailBody = "Hi,\n\n"
				+ "We received a request to reset your password. Click the link below to reset it:\n\n" + resetLink
				+ "\n\n" + "This link will expire in 1 hour.\n\n"
				+ "If you didn't request a password reset, please ignore this email.\n\n" + "Best regards,\n\n"
				+ "SweetScort Team";

		deliver(toEmail, "SweetScort - Password Reset", emailBody, resetLink, "Password reset");
	}

	private void deliver(String toEmail, String subject, String body, String link, String kind) {
		if (!isSmtpReady()) {
			logger.warn("{} email for {} was not sent because SMTP is not configured. Link: {}", kind, toEmail,
					link);
			return;
		}

		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(resolveFrom());
		message.setTo(toEmail);
		message.setSubject(subject);
		message.setText(body);

		try {
			mailSender.send(message);
			logger.info("{} email sent to {}", kind, toEmail);
		} catch (Exception exception) {
			logger.error("Failed to send {} email to {}: {}", kind, toEmail, exception.getMessage(), exception);
			throw new EmailDeliveryException("Could not send the " + kind.toLowerCase() + " email", exception);
		}
	}

	private boolean isSmtpReady() {
		return mailEnabled && mailUsername != null && !mailUsername.isBlank();
	}

	private String resolveFrom() {
		if (configuredFrom != null && !configuredFrom.isBlank()) {
			return configuredFrom;
		}
		if (mailUsername != null && !mailUsername.isBlank()) {
			return mailUsername;
		}
		return DEFAULT_FROM;
	}
}
