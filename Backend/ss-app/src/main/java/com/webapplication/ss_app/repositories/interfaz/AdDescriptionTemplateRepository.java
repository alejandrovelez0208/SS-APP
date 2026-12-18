package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AdDescriptionTemplate;

public interface AdDescriptionTemplateRepository extends JpaRepository<AdDescriptionTemplate, Long> {

	List<AdDescriptionTemplate> findByActiveTrueOrderBySortOrderAscIdAsc();

	List<AdDescriptionTemplate> findAllByOrderBySortOrderAscIdAsc();
}