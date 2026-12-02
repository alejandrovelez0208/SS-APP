package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.entity.ProfilePhoto;

public interface ProfilePhotoRepository extends JpaRepository<ProfilePhoto, Long> {

	List<ProfilePhoto> findByModerationStatusOrderByCreatedAtAsc(ModerationStatus status);
}
