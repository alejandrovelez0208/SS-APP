package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.webapplication.ss_app.entity.MemberPreference;
import com.webapplication.ss_app.entity.User;

public interface MemberPreferenceRepository extends JpaRepository<MemberPreference, Long> {

	Optional<MemberPreference> findByUser_Email(String email);

	void deleteByUser(User user);

	@Query("SELECT m.avatarUrl FROM MemberPreference m WHERE m.avatarUrl IS NOT NULL")
	java.util.List<String> findAllAvatarUrls();
}
