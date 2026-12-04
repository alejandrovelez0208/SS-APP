package com.webapplication.ss_app.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.EmailOutboxStatus;
import com.webapplication.ss_app.entity.EmailOutbox;
import com.webapplication.ss_app.repositories.interfaz.EmailOutboxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailOutboxProcessor {

	private static final Logger logger = LoggerFactory.getLogger(EmailOutboxProcessor.class);

	private static final int MAX_ATTEMPTS = 5;

	private final EmailOutboxRepository repository;

	private final JavaMailSender mailSender;

	@Value("${spring.mail.username:}")
	private String mailUsername;

	@Value("${app.mail.from:}")
	private String configuredFrom;

	@Value("${app.mail.enabled:true}")
	private boolean mailEnabled;

	@Scheduled(fixedDelay = 10_000)
	@Transactional
	public void process() {
		List<EmailOutbox> pending = repository
				.findTop20ByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(EmailOutboxStatus.PENDING, Instant.now());

		for (EmailOutbox email : pending) {
			deliver(email);
			repository.save(email);
		}
	}

	private void deliver(EmailOutbox email) {
		if (!smtpReady()) {
			logger.warn("SMTP not configured. Email to {} was written to the log. Subject: {} | Body: {}",
					email.getToEmail(), email.getSubject(), email.getBody());
			email.setStatus(EmailOutboxStatus.SENT);
			email.setAttempts(email.getAttempts() + 1);
			return;
		}

		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(resolveFrom());
			message.setTo(email.getToEmail());
			message.setSubject(email.getSubject());
			message.setText(email.getBody());
			mailSender.send(message);

			email.setStatus(EmailOutboxStatus.SENT);
			email.setAttempts(email.getAttempts() + 1);
			email.setLastError(null);
		} catch (Exception exception) {
			int attempts = email.getAttempts() + 1;
			email.setAttempts(attempts);
			email.setLastError(truncate(exception.getMessage()));
			email.setStatus(attempts >= MAX_ATTEMPTS ? EmailOutboxStatus.FAILED : EmailOutboxStatus.PENDING);
			email.setNextAttemptAt(Instant.now().plus(Duration.ofMinutes(Math.min(60, 1L << attempts))));
			logger.error("Failed to send email to {} (attempt {}): {}", email.getToEmail(), attempts,
					exception.getMessage());
		}
	}

	private boolean smtpReady() {
		return mailEnabled && mailUsername != null && !mailUsername.isBlank();
	}

	private String resolveFrom() {
		if (configuredFrom != null && !configuredFrom.isBlank()) {
			return configuredFrom;
		}
		if (mailUsername != null && !mailUsername.isBlank()) {
			return mailUsername;
		}
		return "no-reply@ss-app.local";
	}

	private String truncate(String value) {
		if (value == null) {
			return null;
		}
		return value.length() > 500 ? value.substring(0, 500) : value;
	}
}
