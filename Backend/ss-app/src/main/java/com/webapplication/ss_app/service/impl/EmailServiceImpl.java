package com.webapplication.ss_app.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.webapplication.ss_app.service.interfaz.EmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

	private final EmailOutboxService outboxService;

	private final SiteConfigService siteConfigService;

	@Value("${app.frontend.url:http://localhost:4200}")
	private String frontendUrl;

	@Override
	public void sendVerificationEmail(String toEmail, String token) {
		String verificationLink = frontendUrl + "/verify-email?token=" + token;
		String brand = siteConfigService.valueOr("brand_name", "");

		String body = "Welcome to " + brand + "!\n\n"
				+ "Thank you for registering. Please verify your email address by clicking the link below:\n\n"
				+ verificationLink + "\n\n" + "This link will expire in 24 hours.\n\n"
				+ "If you didn't create this account, please ignore this email.\n\n" + "Best regards,\n"
				+ brand + " Team";

		outboxService.enqueue(toEmail, brand + " - Verify your email", body);
	}

	@Override
	public void sendPasswordResetEmail(String toEmail, String token) {
		String resetLink = frontendUrl + "/reset-password?token=" + token;
		String brand = siteConfigService.valueOr("brand_name", "");

		String body = "Hi,\n\n"
				+ "We received a request to reset your password. Click the link below to reset it:\n\n" + resetLink
				+ "\n\n" + "This link will expire in 1 hour.\n\n"
				+ "If you didn't request a password reset, please ignore this email.\n\n" + "Best regards,\n\n"
				+ brand + " Team";

		outboxService.enqueue(toEmail, brand + " - Password Reset", body);
	}
}