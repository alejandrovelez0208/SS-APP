package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.Zone;

public interface ZoneRepository extends JpaRepository<Zone, Long> {

	Optional<Zone> findBySlugAndActiveTrue(String slug);

	List<Zone> findByActiveTrueOrderByNameAsc();

	List<Zone> findAllByOrderByCityAscNameAsc();
}
