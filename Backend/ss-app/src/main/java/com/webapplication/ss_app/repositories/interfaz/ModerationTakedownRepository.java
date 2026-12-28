package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.webapplication.ss_app.entity.ModerationTakedown;

public interface ModerationTakedownRepository extends JpaRepository<ModerationTakedown, Long> {
	List<ModerationTakedown> findAllByOrderByCreatedAtDesc();
}
