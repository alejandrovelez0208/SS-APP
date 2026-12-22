package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.dtos.enums.AdStatus;
import com.webapplication.ss_app.entity.Ad;

public interface AdRepository extends JpaRepository<Ad, Long> {

	List<Ad> findByProfile_Account_IdAccountOrderByUpdatedAtDesc(Long accountId);

	List<Ad> findByProfile_IdOrderByUpdatedAtDesc(Long profileId);

	List<Ad> findByProfile_Account_IdAccountAndStatus(Long accountId, AdStatus status);

	List<Ad> findByProfile_IdAndStatus(Long profileId, AdStatus status);

	Optional<Ad> findBySlug(String slug);

	Optional<Ad> findFirstByProfile_IdAndStatus(Long profileId, AdStatus status);

	@Query("""
			SELECT DISTINCT a
			FROM Ad a
			JOIN FETCH a.profile p
			JOIN FETCH p.account acc
			LEFT JOIN FETCH acc.owner
			LEFT JOIN FETCH a.photos ap
			LEFT JOIN FETCH ap.photo
			LEFT JOIN FETCH a.coverPhoto
			WHERE a.id = :id
			""")
	Optional<Ad> findByIdWithDetails(@Param("id") Long id);

	@Query("""
			SELECT DISTINCT a
			FROM Ad a
			JOIN FETCH a.profile p
			JOIN FETCH p.account acc
			LEFT JOIN FETCH acc.owner
			LEFT JOIN FETCH a.photos ap
			LEFT JOIN FETCH ap.photo
			LEFT JOIN FETCH a.coverPhoto
			WHERE a.slug = :slug
			""")
	Optional<Ad> findBySlugWithDetails(@Param("slug") String slug);

	@Query("""
			SELECT a
			FROM Ad a
			JOIN FETCH a.profile p
			JOIN FETCH p.account acc
			LEFT JOIN FETCH acc.owner
			WHERE a.id IN :ids
			""")
	List<Ad> findByIdsWithProfile(@Param("ids") java.util.Collection<Long> ids);

	@Query("""
			SELECT a
			FROM Ad a
			JOIN FETCH a.profile p
			JOIN FETCH p.account acc
			LEFT JOIN FETCH acc.owner
			WHERE a.status = :status
			ORDER BY a.updatedAt DESC
			""")
	List<Ad> findByStatusWithProfile(@Param("status") AdStatus status);

	@Query(value = """
			SELECT a.id
			FROM Ad a
			JOIN a.profile p
			JOIN p.account acc
			JOIN acc.owner u
			JOIN a.coverPhoto cp
			WHERE a.status = :activeStatus
			  AND acc.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.status <> 'INACTIVE'
			  AND a.city IS NOT NULL AND TRIM(a.city) <> ''
			  AND a.zoneSlug IS NOT NULL AND TRIM(a.zoneSlug) <> ''
			  AND cp.moderationStatus = 'APPROVED'
			  AND (LOWER(a.title) LIKE :searchPattern OR LOWER(COALESCE(a.city, '')) LIKE :searchPattern)
			  AND (:city = '' OR LOWER(COALESCE(a.city, '')) = LOWER(:city))
			  AND (:zone = '' OR COALESCE(a.zoneSlug, '') = :zone)
			  AND (:gender IS NULL OR p.gender = :gender)
			  AND (:serviceId = -1 OR EXISTS (SELECT s.id FROM a.services s WHERE s.id = :serviceId))
			  AND (:modalityId = -1 OR EXISTS (SELECT m.id FROM a.modalities m WHERE m.id = :modalityId))
			  AND (:availableNow = false OR (a.availableNowUntil IS NOT NULL AND a.availableNowUntil > :now))
			ORDER BY CASE WHEN a.featuredUntil > :now THEN 0 ELSE 1 END, a.publishedAt DESC, a.updatedAt DESC
			""", countQuery = """
			SELECT COUNT(a)
			FROM Ad a
			JOIN a.profile p
			JOIN p.account acc
			JOIN acc.owner u
			JOIN a.coverPhoto cp
			WHERE a.status = :activeStatus
			  AND acc.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.status <> 'INACTIVE'
			  AND a.city IS NOT NULL AND TRIM(a.city) <> ''
			  AND a.zoneSlug IS NOT NULL AND TRIM(a.zoneSlug) <> ''
			  AND cp.moderationStatus = 'APPROVED'
			  AND (LOWER(a.title) LIKE :searchPattern OR LOWER(COALESCE(a.city, '')) LIKE :searchPattern)
			  AND (:city = '' OR LOWER(COALESCE(a.city, '')) = LOWER(:city))
			  AND (:zone = '' OR COALESCE(a.zoneSlug, '') = :zone)
			  AND (:gender IS NULL OR p.gender = :gender)
			  AND (:serviceId = -1 OR EXISTS (SELECT s.id FROM a.services s WHERE s.id = :serviceId))
			  AND (:modalityId = -1 OR EXISTS (SELECT m.id FROM a.modalities m WHERE m.id = :modalityId))
			  AND (:availableNow = false OR (a.availableNowUntil IS NOT NULL AND a.availableNowUntil > :now))
			""")
	Page<Long> findPublicAdIds(@Param("activeStatus") AdStatus activeStatus,
			@Param("accountStatus") com.webapplication.ss_app.dtos.enums.AccountStatus accountStatus,
			@Param("searchPattern") String searchPattern, @Param("city") String city,
			@Param("zone") String zone, @Param("gender") com.webapplication.ss_app.dtos.enums.Gender gender,
			@Param("serviceId") Long serviceId, @Param("modalityId") Long modalityId,
			@Param("availableNow") boolean availableNow, @Param("now") java.time.Instant now, Pageable pageable);

	boolean existsBySlug(String slug);

	boolean existsBySlugAndIdNot(String slug, Long id);

	long countByProfile_Account_IdAccountAndStatus(Long accountId, AdStatus status);

	long countByProfile_IdAndStatus(Long profileId, AdStatus status);

	@Query("""
			SELECT COUNT(a)
			FROM Ad a
			WHERE a.profile.id = :profileId
			  AND a.status = :status
			  AND LOWER(COALESCE(a.city, '')) = LOWER(COALESCE(:city, ''))
			  AND COALESCE(a.zoneSlug, '') = COALESCE(:zoneSlug, '')
			  AND a.id <> :excludeId
			""")
	long countActiveSameZoneForProfile(@Param("profileId") Long profileId, @Param("status") AdStatus status,
			@Param("city") String city, @Param("zoneSlug") String zoneSlug, @Param("excludeId") Long excludeId);

	@Query("""
			SELECT COUNT(a)
			FROM Ad a
			WHERE a.profile.account.idAccount = :accountId
			  AND a.status = :status
			  AND a.coverPhoto.id = :coverPhotoId
			  AND LOWER(COALESCE(a.city, '')) = LOWER(COALESCE(:city, ''))
			  AND COALESCE(a.zoneSlug, '') = COALESCE(:zoneSlug, '')
			  AND a.id <> :excludeId
			""")
	long countActiveSameCoverAndZoneForAccount(@Param("accountId") Long accountId,
			@Param("status") AdStatus status, @Param("coverPhotoId") Long coverPhotoId,
			@Param("city") String city, @Param("zoneSlug") String zoneSlug, @Param("excludeId") Long excludeId);

	boolean existsByServices_Id(Long catalogId);

	boolean existsByModalities_Id(Long catalogId);

	@Query("""
			SELECT COUNT(a)
			FROM Ad a
			JOIN a.profile p
			JOIN p.account acc
			JOIN acc.owner u
			JOIN a.coverPhoto cp
			WHERE a.zoneSlug = :zoneSlug
			  AND a.status = :activeStatus
			  AND acc.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.status <> 'INACTIVE'
			  AND a.city IS NOT NULL AND TRIM(a.city) <> ''
			  AND a.zoneSlug IS NOT NULL AND TRIM(a.zoneSlug) <> ''
			  AND cp.moderationStatus = 'APPROVED'
			""")
	long countPublicByZoneSlug(@Param("zoneSlug") String zoneSlug,
			@Param("activeStatus") AdStatus activeStatus,
			@Param("accountStatus") com.webapplication.ss_app.dtos.enums.AccountStatus accountStatus);

	@Query("""
			SELECT a.id
			FROM Ad a
			JOIN a.profile p
			JOIN p.account acc
			JOIN acc.owner u
			JOIN a.coverPhoto cp
			WHERE a.zoneSlug = :zoneSlug
			  AND a.status = :activeStatus
			  AND acc.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.status <> 'INACTIVE'
			  AND a.city IS NOT NULL AND TRIM(a.city) <> ''
			  AND a.zoneSlug IS NOT NULL AND TRIM(a.zoneSlug) <> ''
			  AND cp.moderationStatus = 'APPROVED'
			ORDER BY CASE WHEN a.featuredUntil > :now THEN 0 ELSE 1 END, a.publishedAt DESC, a.updatedAt DESC
			""")
	List<Long> findPublicAdIdsByZoneOrdered(@Param("zoneSlug") String zoneSlug,
			@Param("activeStatus") AdStatus activeStatus,
			@Param("accountStatus") com.webapplication.ss_app.dtos.enums.AccountStatus accountStatus,
			@Param("now") java.time.Instant now);

	@Query("""
			SELECT a.profile.id
			FROM Ad a
			JOIN a.profile p
			JOIN p.account acc
			JOIN acc.owner u
			JOIN a.coverPhoto cp
			WHERE a.zoneSlug = :zoneSlug
			  AND p.verificationLevel = :level
			  AND a.status = :activeStatus
			  AND acc.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.status <> 'INACTIVE'
			  AND a.city IS NOT NULL AND TRIM(a.city) <> ''
			  AND a.zoneSlug IS NOT NULL AND TRIM(a.zoneSlug) <> ''
			  AND cp.moderationStatus = 'APPROVED'
			""")
	List<Long> findPublicProfileIdsByZoneAndLevel(@Param("zoneSlug") String zoneSlug,
			@Param("level") com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel level,
			@Param("activeStatus") AdStatus activeStatus,
			@Param("accountStatus") com.webapplication.ss_app.dtos.enums.AccountStatus accountStatus);
}

