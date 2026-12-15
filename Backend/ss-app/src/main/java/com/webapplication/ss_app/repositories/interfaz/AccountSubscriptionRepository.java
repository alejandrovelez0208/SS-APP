package com.webapplication.ss_app.repositories.interfaz;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.dtos.enums.PlanCode;
import com.webapplication.ss_app.dtos.enums.SubscriptionStatus;
import com.webapplication.ss_app.entity.AccountSubscription;

public interface AccountSubscriptionRepository extends JpaRepository<AccountSubscription, Long> {

	Optional<AccountSubscription> findByAccount_IdAccount(Long accountId);

	List<AccountSubscription> findByPlanCodeAndStatus(PlanCode planCode, SubscriptionStatus status);
}
