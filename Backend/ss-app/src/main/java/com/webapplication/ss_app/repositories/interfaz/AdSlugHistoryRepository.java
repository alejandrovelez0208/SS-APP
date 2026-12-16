package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AdSlugHistory;

public interface AdSlugHistoryRepository extends JpaRepository<AdSlugHistory, Long> {

	Optional<AdSlugHistory> findFirstByOldSlugOrderByCreatedAtDesc(String oldSlug);
}
