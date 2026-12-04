package com.webapplication.ss_app.repositories.interfaz;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webapplication.ss_app.entity.RefreshToken;
import com.webapplication.ss_app.entity.User;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	List<RefreshToken> findByUserAndRevokedFalse(User user);

	void deleteByUser(User user);

	void deleteByExpiresAtBefore(Instant instant);

	void deleteByRevokedTrue();

	@Query("SELECT COUNT(t) FROM RefreshToken t WHERE t.user = :user AND t.revoked = false")
	long countActiveByUser(@Param("user") User user);
}
