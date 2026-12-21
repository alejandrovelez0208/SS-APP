package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.entity.ProfileContactEvent;

public interface ProfileContactEventRepository extends JpaRepository<ProfileContactEvent, Long> {

	long countByProfileIdAndEventTypeAndIpHashAndOccurredAtAfter(Long profileId, String eventType, String ipHash,
			Instant after);

	long countByProfileIdAndEventTypeAndOccurredAtBetween(Long profileId, String eventType, Instant from,
			Instant to);

	long countByProfileIdAndEventTypeAndOccurredAtAfter(Long profileId, String eventType, Instant after);

	long countByAdIdAndEventTypeAndOccurredAtAfter(Long adId, String eventType, Instant after);

	long countByAdIdAndEventTypeAndOccurredAtBetween(Long adId, String eventType, Instant from, Instant to);

	@Query("""
			SELECT COUNT(e)
			FROM ProfileContactEvent e
			WHERE e.profileId IN :profileIds
			  AND e.eventType = :eventType
			  AND e.occurredAt >= :after
			""")
	long countByProfileIdsAndEventTypeAndOccurredAtAfter(@Param("profileIds") Collection<Long> profileIds,
			@Param("eventType") String eventType, @Param("after") Instant after);

	List<ProfileContactEvent> findByProfileIdAndOccurredAtAfter(Long profileId, Instant after);

	List<ProfileContactEvent> findByProfileIdInAndOccurredAtAfter(Collection<Long> profileIds, Instant after);
}
