package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.Account;

public interface AccountRepository extends JpaRepository<Account, Long> {

	Optional<Account> findByIdentity_Id(Long identityId);

	boolean existsByIdentity_Id(Long identityId);

	Optional<Account> findByWeeklyUnsubscribeToken(String token);
}
