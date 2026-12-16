package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.entity.ProfileVideo;

public interface ProfileVideoRepository extends JpaRepository<ProfileVideo, Long> {

	List<ProfileVideo> findByProfile_IdOrderByCreatedAtDesc(Long profileId);

	List<ProfileVideo> findByModerationStatusOrderByCreatedAtAsc(ModerationStatus status);

	Optional<ProfileVideo> findFirstByProfile_IdAndModerationStatusOrderByCreatedAtDesc(Long profileId,
			ModerationStatus status);
}
