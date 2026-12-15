package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.ProfileBoost;

public interface ProfileBoostRepository extends JpaRepository<ProfileBoost, Long> {

	List<ProfileBoost> findByAccountIdOrderByCreatedAtDesc(Long accountId);

	List<ProfileBoost> findByProfileIdAndEndsAtAfter(Long profileId, Instant now);
}
