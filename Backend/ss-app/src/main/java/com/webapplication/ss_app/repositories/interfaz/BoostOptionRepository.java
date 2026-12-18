package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.BoostOption;

public interface BoostOptionRepository extends JpaRepository<BoostOption, Long> {

	List<BoostOption> findByActiveTrueOrderBySortOrderAscDaysAsc();

	List<BoostOption> findAllByOrderBySortOrderAscDaysAsc();

	Optional<BoostOption> findByDaysAndActiveTrue(int days);
}