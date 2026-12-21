package com.webapplication.ss_app.repositories.interfaz;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;

/**
 * Perfil = datos de la persona (RF-37). Sin columnas ni relaciones de anuncio.
 */
public interface ProfileRepository extends JpaRepository<Profile, Long> {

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
			      )
			  AND (:accountType IS NULL OR a.type = :accountType)
			  AND (:status IS NULL OR p.status = :status)
			  AND (:verificationStatus IS NULL OR p.verificationStatus = :verificationStatus)
			ORDER BY p.updatedAt DESC
			""")
	List<Profile> findAllForAdmin(@Param("searchPattern") String searchPattern,
			@Param("accountType") AccountType accountType, @Param("status") ProfileStatus status,
			@Param("verificationStatus") VerificationStatus verificationStatus);

	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.id = :id
			""")
	Optional<Profile> findByIdWithAccountAndPhotos(@Param("id") Long id);

	@Query("SELECT c FROM Profile p JOIN p.channels c WHERE p.id = :id ORDER BY c.name ASC")
	List<Catalog> findChannelsByProfileId(@Param("id") Long id);

	@Query(value = """
			SELECT p.id
			FROM Profile p
			JOIN p.account a
			LEFT JOIN a.owner u
			WHERE (
			        LOWER(p.profileName) LIKE :searchPattern
			        OR LOWER(a.userName) LIKE :searchPattern
			        OR LOWER(u.email) LIKE :searchPattern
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
			      )
			  AND (:accountType IS NULL OR a.type = :accountType)
			  AND (:status IS NULL OR p.status = :status)
			  AND (:verificationStatus IS NULL OR p.verificationStatus = :verificationStatus)
			""")
	Page<Long> findAdminProfileIds(@Param("searchPattern") String searchPattern,
			@Param("accountType") AccountType accountType, @Param("status") ProfileStatus status,
			@Param("verificationStatus") VerificationStatus verificationStatus, Pageable pageable);

	@Query("""
			SELECT DISTINCT p
			FROM Profile p
			JOIN FETCH p.account a
			LEFT JOIN FETCH a.owner
			LEFT JOIN FETCH p.photos
			WHERE p.id IN :ids
			""")
	List<Profile> findByIdsWithAccountAndPhotos(@Param("ids") Collection<Long> ids);

	@Query("SELECT p.status, COUNT(p) FROM Profile p GROUP BY p.status")
	List<Object[]> countProfilesByStatus();

	@Query("""
			SELECT p.id AS profileId,
			       COUNT(DISTINCT c.id) AS servicesCount,
			       COUNT(DISTINCT c.id) AS channelsCount
			FROM Profile p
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

	boolean existsByChannels_Id(Long catalogId);

	Optional<Profile> findFirstByAccount_IdAccount(Long accountId);

	Optional<Profile> findFirstByAccount_IdAccountOrderByIdAsc(Long accountId);
}
