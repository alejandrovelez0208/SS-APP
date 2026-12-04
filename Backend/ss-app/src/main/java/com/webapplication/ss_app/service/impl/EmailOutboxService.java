package com.webapplication.ss_app.service.impl;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.EmailOutboxStatus;
import com.webapplication.ss_app.entity.EmailOutbox;
import com.webapplication.ss_app.repositories.interfaz.EmailOutboxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailOutboxService {

	private final EmailOutboxRepository repository;

	@Transactional
	public void enqueue(String toEmail, String subject, String body) {
		EmailOutbox email = new EmailOutbox();
		email.setToEmail(toEmail);
		email.setSubject(subject);
		email.setBody(body);
		email.setStatus(EmailOutboxStatus.PENDING);
		email.setNextAttemptAt(Instant.now());
		repository.save(email);
	}
}
