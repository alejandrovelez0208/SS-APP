package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AccountSubscription;

public interface AccountSubscriptionRepository extends JpaRepository<AccountSubscription, Long> {

	Optional<AccountSubscription> findByAccount_IdAccount(Long accountId);
}
