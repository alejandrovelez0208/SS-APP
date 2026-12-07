package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.dtos.enums.TransferStatus;
import com.webapplication.ss_app.entity.ProfileTransferRequest;

public interface ProfileTransferRequestRepository extends JpaRepository<ProfileTransferRequest, Long> {

	boolean existsByProfile_IdAndStatusIn(Long profileId, List<TransferStatus> statuses);

	@Query("""
			SELECT t
			FROM ProfileTransferRequest t
			JOIN FETCH t.profile
			JOIN FETCH t.fromAccount fa
			LEFT JOIN FETCH fa.owner
			JOIN FETCH t.toAccount ta
			LEFT JOIN FETCH ta.owner
			WHERE t.id = :id
			""")
	Optional<ProfileTransferRequest> findByIdWithDetails(@Param("id") Long id);

	@Query("""
			SELECT t
			FROM ProfileTransferRequest t
			JOIN FETCH t.profile
			JOIN FETCH t.fromAccount fa
			LEFT JOIN FETCH fa.owner
			JOIN FETCH t.toAccount ta
			LEFT JOIN FETCH ta.owner
			WHERE t.fromAccount.idAccount = :accountId
			ORDER BY t.createdAt DESC
			""")
	List<ProfileTransferRequest> findIncoming(@Param("accountId") Long accountId);

	@Query("""
			SELECT t
			FROM ProfileTransferRequest t
			JOIN FETCH t.profile
			JOIN FETCH t.fromAccount fa
			LEFT JOIN FETCH fa.owner
			JOIN FETCH t.toAccount ta
			LEFT JOIN FETCH ta.owner
			WHERE t.toAccount.idAccount = :accountId
			ORDER BY t.createdAt DESC
			""")
	List<ProfileTransferRequest> findOutgoing(@Param("accountId") Long accountId);

	@Query(value = """
			SELECT t
			FROM ProfileTransferRequest t
			JOIN FETCH t.profile
			JOIN FETCH t.fromAccount fa
			LEFT JOIN FETCH fa.owner
			JOIN FETCH t.toAccount ta
			LEFT JOIN FETCH ta.owner
			WHERE (:status IS NULL OR t.status = :status)
			ORDER BY t.createdAt DESC
			""", countQuery = """
			SELECT COUNT(t)
			FROM ProfileTransferRequest t
			WHERE (:status IS NULL OR t.status = :status)
			""")
	Page<ProfileTransferRequest> findForAdmin(@Param("status") TransferStatus status, Pageable pageable);
}
