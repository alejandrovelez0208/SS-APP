package com.webapplication.ss_app.repositories.interfaz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.entity.ProfileVerificationEvent;

public interface ProfileVerificationEventRepository extends JpaRepository<ProfileVerificationEvent, Long> {

	boolean existsByEventTypeAndAccountId(String eventType, Long accountId);

	@Query("SELECT COUNT(DISTINCT e.accountId) FROM ProfileVerificationEvent e WHERE e.eventType = :eventType")
	long countDistinctAccountsByEventType(@Param("eventType") String eventType);
}
