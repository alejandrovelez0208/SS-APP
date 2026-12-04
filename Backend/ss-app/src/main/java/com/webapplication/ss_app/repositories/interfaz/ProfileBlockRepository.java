package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.ProfileBlock;

public interface ProfileBlockRepository extends JpaRepository<ProfileBlock, Long> {

	List<ProfileBlock> findByUser_EmailOrderByCreatedAtDesc(String email);

	Optional<ProfileBlock> findByUser_EmailAndProfile_Id(String email, Long profileId);

	void deleteByUser_EmailAndProfile_Id(String email, Long profileId);
}
