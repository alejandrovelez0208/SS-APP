package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.dtos.enums.VerificationLevel;
import com.webapplication.ss_app.dtos.enums.VerificationRequestStatus;
import com.webapplication.ss_app.entity.VerificationRequest;

public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, Long> {

	boolean existsByAccount_IdAccountAndLevelAndStatus(Long accountId, VerificationLevel level,
			VerificationRequestStatus status);

	boolean existsByProfile_IdAndLevelAndStatus(Long profileId, VerificationLevel level,
			VerificationRequestStatus status);

	Optional<VerificationRequest> findByProviderReference(String providerReference);

	boolean existsByProviderEventId(String providerEventId);

	List<VerificationRequest> findByProviderAndStatusAndSubmittedAtAfter(String provider,
			VerificationRequestStatus status, java.time.Instant after);

	List<VerificationRequest> findByStatusAndSubmittedAtBefore(VerificationRequestStatus status,
			java.time.Instant before);

	long countByStatus(VerificationRequestStatus status);

	List<VerificationRequest> findByAccount_IdAccountOrderBySubmittedAtDesc(Long accountId);

	@Query(value = """
			SELECT r
			FROM VerificationRequest r
			JOIN FETCH r.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH r.profile
			WHERE (:status IS NULL OR r.status = :status)
			  AND (:level IS NULL OR r.level = :level)
			  AND (:escalated IS NULL OR r.escalated = :escalated)
			  AND (LOWER(a.userName) LIKE :search
			       OR LOWER(a.owner.email) LIKE :search
			       OR LOWER(r.profile.profileName) LIKE :search)
			ORDER BY r.submittedAt ASC
			""", countQuery = """
			SELECT COUNT(r)
			FROM VerificationRequest r
			JOIN r.account a
			LEFT JOIN a.owner
			LEFT JOIN r.profile
			WHERE (:status IS NULL OR r.status = :status)
			  AND (:level IS NULL OR r.level = :level)
			  AND (:escalated IS NULL OR r.escalated = :escalated)
			  AND (LOWER(a.userName) LIKE :search
			       OR LOWER(a.owner.email) LIKE :search
			       OR LOWER(r.profile.profileName) LIKE :search)
			""")
	Page<VerificationRequest> findForAdmin(@Param("status") VerificationRequestStatus status,
			@Param("level") VerificationLevel level, @Param("escalated") Boolean escalated,
			@Param("search") String search, Pageable pageable);

	@Query("""
			SELECT DISTINCT r
			FROM VerificationRequest r
			JOIN FETCH r.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH r.profile
			LEFT JOIN FETCH r.documents
			WHERE r.id = :id
			""")
	Optional<VerificationRequest> findByIdWithDetails(@Param("id") Long id);
}
