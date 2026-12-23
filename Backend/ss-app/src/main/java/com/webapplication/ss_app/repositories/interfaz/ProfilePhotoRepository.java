package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.entity.ProfilePhoto;

public interface ProfilePhotoRepository extends JpaRepository<ProfilePhoto, Long> {

	List<ProfilePhoto> findByModerationStatusOrderByCreatedAtAsc(ModerationStatus status);

	List<ProfilePhoto> findByProfile_IdAndModerationStatusAndVisibilityOrderByPrimaryPhotoDescSortOrderAscIdAsc(
			Long profileId, ModerationStatus moderationStatus, PhotoVisibility visibility);

	@Query("SELECT p.storageKey FROM ProfilePhoto p WHERE p.storageKey IS NOT NULL")
	List<String> findAllStorageKeys();
}
