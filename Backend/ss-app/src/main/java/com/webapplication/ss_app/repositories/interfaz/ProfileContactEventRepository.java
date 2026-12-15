package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.ProfileContactEvent;

public interface ProfileContactEventRepository extends JpaRepository<ProfileContactEvent, Long> {

	long countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(Long profileId, String eventType, String ipHash,
			Instant after);

	long countByProfileIdAndEventTypeAndOccurredAtBetween(Long profileId, String eventType, Instant from,
			Instant to);
}
