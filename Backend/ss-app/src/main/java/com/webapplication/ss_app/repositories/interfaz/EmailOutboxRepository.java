package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.EmailOutboxStatus;
import com.webapplication.ss_app.entity.EmailOutbox;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {

	List<EmailOutbox> findTop20ByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(EmailOutboxStatus status,
			Instant now);
}
