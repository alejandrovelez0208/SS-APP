package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.webapplication.ss_app.entity.UserNotification;

public interface UserNotificationRepository extends JpaRepository<UserNotification, Long> {
	List<UserNotification> findByAccountIdOrderByCreatedAtDesc(Long accountId);
	List<UserNotification> findByAccountIdAndReadAtIsNullOrderByCreatedAtDesc(Long accountId);
	Optional<UserNotification> findByIdAndAccountId(Long id, Long accountId);
}
