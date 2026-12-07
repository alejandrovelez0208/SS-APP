package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.VerifiedIdentity;

public interface VerifiedIdentityRepository extends JpaRepository<VerifiedIdentity, Long> {

	Optional<VerifiedIdentity> findByDocumentHash(String documentHash);

	boolean existsByDocumentHash(String documentHash);
}
