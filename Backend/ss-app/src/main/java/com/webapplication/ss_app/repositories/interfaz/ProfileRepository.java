package com.webapplication.ss_app.repositories.interfaz;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

	/**
	 * Trae los perfiles de una cuenta con sus fotos ya cargadas, evitando el
	 * LazyInitializationException y el N+1 al contar fotos.
	 */
	@Query("SELECT DISTINCT p FROM Profile p LEFT JOIN FETCH p.photos WHERE p.account.idAccount = :accountId ORDER BY p.id ASC")
	List<Profile> findByAccountIdWithPhotos(@Param("accountId") Long accountId);

	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner u
			LEFT JOIN FETCH p.photos
			WHERE (
			        LOWER(p.profileName) LIKE :searchPattern
			        OR LOWER(a.userName) LIKE :searchPattern
			        OR LOWER(u.email) LIKE :searchPattern
			        OR LOWER(p.city) LIKE :searchPattern
			      )
			  AND (:accountType IS NULL OR a.type = :accountType)
			  AND (:status IS NULL OR p.status = :status)
			  AND (:verificationStatus IS NULL OR p.verificationStatus = :verificationStatus)
			ORDER BY p.updatedAt DESC
			""")
	List<Profile> findAllForAdmin(@Param("searchPattern") String searchPattern,
			@Param("accountType") AccountType accountType, @Param("status") ProfileStatus status,
			@Param("verificationStatus") VerificationStatus verificationStatus);

	/**
	 * Detalle de un perfil con cuenta, dueÃ±o y fotos cargadas.
	 */
	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.id = :id
			""")
	Optional<Profile> findByIdWithAccountAndPhotos(@Param("id") Long id);

	@Query("SELECT s FROM Profile p JOIN p.services s WHERE p.id = :id ORDER BY s.name ASC")
	List<Catalog> findServicesByProfileId(@Param("id") Long id);

	@Query("SELECT d FROM Profile p JOIN p.departures d WHERE p.id = :id ORDER BY d.name ASC")
	List<Catalog> findDeparturesByProfileId(@Param("id") Long id);

	@Query("SELECT c FROM Profile p JOIN p.channels c WHERE p.id = :id ORDER BY c.name ASC")
	List<Catalog> findChannelsByProfileId(@Param("id") Long id);

	@Query("SELECT m FROM Profile p JOIN p.modalities m WHERE p.id = :id ORDER BY m.name ASC")
	List<Catalog> findModalitiesByProfileId(@Param("id") Long id);

	/**
	 * IDs paginados para el listado admin. No hace fetch de colecciones para
	 * que el paginado y el count se ejecuten correctamente en base de datos.
	 */
	@Query(value = """
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			LEFT JOIN a.owner u
			WHERE (
			        LOWER(p.profileName) LIKE :searchPattern
			        OR LOWER(a.userName) LIKE :searchPattern
			        OR LOWER(u.email) LIKE :searchPattern
			        OR LOWER(p.city) LIKE :searchPattern
			      )
			  AND (:accountType IS NULL OR a.type = :accountType)
			  AND (:status IS NULL OR p.status = :status)
			  AND (:verificationStatus IS NULL OR p.verificationStatus = :verificationStatus)
			ORDER BY p.updatedAt DESC
			""", countQuery = """
			SELECT COUNT(p)
			FROM Profile p
			JOIN p.account a
			LEFT JOIN a.owner u
			WHERE (
			        LOWER(p.profileName) LIKE :searchPattern
			        OR LOWER(a.userName) LIKE :searchPattern
			        OR LOWER(u.email) LIKE :searchPattern
			        OR LOWER(p.city) LIKE :searchPattern
			      )
			  AND (:accountType IS NULL OR a.type = :accountType)
			  AND (:status IS NULL OR p.status = :status)
			  AND (:verificationStatus IS NULL OR p.verificationStatus = :verificationStatus)
			""")
	Page<Long> findAdminProfileIds(@Param("searchPattern") String searchPattern,
			@Param("accountType") AccountType accountType, @Param("status") ProfileStatus status,
			@Param("verificationStatus") VerificationStatus verificationStatus, Pageable pageable);

	/**
	 * Carga completa de los perfiles de una pÃ¡gina por IDs.
	 */
	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.id IN :ids
			""")
	List<Profile> findByIdsWithAccountAndPhotos(@Param("ids") Collection<Long> ids);

	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.profileSlug = :slug
			""")
	Optional<Profile> findByProfileSlugWithDetails(@Param("slug") String slug);

	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.adSlug = :slug
			""")
	Optional<Profile> findByAdSlugWithDetails(@Param("slug") String slug);

	boolean existsByAdSlug(String adSlug);

	boolean existsByAdSlugAndIdNot(String adSlug, Long id);

	@Query("""
			SELECT p
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			ORDER BY p.updatedAt DESC
			""")
	List<Profile> findPublicProfilesForSitemap(@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus);

	long countByZoneSlugAndStatusAndVerificationStatus(String zoneSlug, ProfileStatus status,
			VerificationStatus verificationStatus);

	@Query("""
			SELECT COUNT(p)
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.zoneSlug = :zoneSlug
			  AND p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			""")
	long countPublicByZoneSlug(@Param("zoneSlug") String zoneSlug,
			@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus);

	@Query("""
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.zoneSlug = :zoneSlug
			  AND p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			ORDER BY CASE WHEN p.featuredUntil > :now THEN 0 ELSE 1 END, p.updatedAt DESC, p.id DESC
			""")
	List<Long> findPublicProfileIdsByZoneOrdered(@Param("zoneSlug") String zoneSlug,
			@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus,
			@Param("now") java.time.Instant now);

	@Query("""
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.zoneSlug = :zoneSlug
			  AND p.verificationLevel = :level
			  AND p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			""")
	List<Long> findPublicProfileIdsByZoneAndLevel(@Param("zoneSlug") String zoneSlug,
			@Param("level") com.webapplication.ss_app.dtos.enums.ProfileVerificationLevel level,
			@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus);

	@Query("SELECT p.status, COUNT(p) FROM Profile p GROUP BY p.status")
	List<Object[]> countProfilesByStatus();

	@Query(value = """
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			  AND (LOWER(COALESCE(p.adTitle, p.profileName)) LIKE :searchPattern
			       OR LOWER(p.headline) LIKE :searchPattern
			       OR LOWER(p.city) LIKE :searchPattern)
			  AND (:city = '' OR LOWER(p.city) = LOWER(:city))
			  AND (:zone = '' OR p.zoneSlug = :zone)
			  AND (:gender IS NULL OR p.gender = :gender)
			  AND (:serviceId = -1 OR EXISTS (SELECT s.id FROM p.services s WHERE s.id = :serviceId))
			  AND (:modalityId = -1 OR EXISTS (SELECT m.id FROM p.modalities m WHERE m.id = :modalityId))
			  AND (:availableNow = false OR (p.availableNowUntil IS NOT NULL AND p.availableNowUntil > :now))
			ORDER BY CASE WHEN p.featuredUntil > :now THEN 0 ELSE 1 END, p.updatedAt DESC
			""", countQuery = """
			SELECT COUNT(p)
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			  AND (LOWER(COALESCE(p.adTitle, p.profileName)) LIKE :searchPattern
			       OR LOWER(p.headline) LIKE :searchPattern
			       OR LOWER(p.city) LIKE :searchPattern)
			  AND (:city = '' OR LOWER(p.city) = LOWER(:city))
			  AND (:zone = '' OR p.zoneSlug = :zone)
			  AND (:gender IS NULL OR p.gender = :gender)
			  AND (:serviceId = -1 OR EXISTS (SELECT s.id FROM p.services s WHERE s.id = :serviceId))
			  AND (:modalityId = -1 OR EXISTS (SELECT m.id FROM p.modalities m WHERE m.id = :modalityId))
			  AND (:availableNow = false OR (p.availableNowUntil IS NOT NULL AND p.availableNowUntil > :now))
			""")
	Page<Long> findPublicProfileIds(@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus,
			@Param("searchPattern") String searchPattern, @Param("city") String city,
			@Param("zone") String zone, @Param("gender") Gender gender, @Param("serviceId") Long serviceId,
			@Param("modalityId") Long modalityId, @Param("now") java.time.Instant now,
			@Param("availableNow") boolean availableNow, Pageable pageable);

	@Query("""
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			JOIN a.owner u
			WHERE p.status = :activeStatus
			  AND a.status = :accountStatus
			  AND u.isEnabled = true
			  AND p.verificationLevel <> 'NONE'
			  AND p.adStatus = com.webapplication.ss_app.dtos.enums.AdStatus.ACTIVE
			ORDER BY p.updatedAt DESC
			""")
	List<Long> findPublicProfileIdsForSitemap(@Param("activeStatus") ProfileStatus activeStatus,
			@Param("accountStatus") AccountStatus accountStatus);

	/**
	 * Cuenta servicios y canales por perfil en una sola consulta.
	 * Se usa para calcular la completitud sin provocar N+1 ni inflar las
	 * colecciones con productos cartesianos.
	 */
	@Query("""
			SELECT p.id AS profileId,
			       COUNT(DISTINCT s.id) AS servicesCount,
			       COUNT(DISTINCT c.id) AS channelsCount
			FROM Profile p
			LEFT JOIN p.services s
			LEFT JOIN p.channels c
			WHERE p.id IN :profileIds
			GROUP BY p.id
			""")
	List<ProfileCollectionCounts> countServicesAndChannels(@Param("profileIds") Collection<Long> profileIds);

	interface ProfileCollectionCounts {

		Long getProfileId();

		long getServicesCount();

		long getChannelsCount();
	}

	boolean existsByServices_Id(Long catalogId);

	boolean existsByDepartures_Id(Long catalogId);

	boolean existsByChannels_Id(Long catalogId);

	boolean existsByModalities_Id(Long catalogId);

	Optional<Profile> findFirstByAccount_IdAccount(Long accountId);
}
