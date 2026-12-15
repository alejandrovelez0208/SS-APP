package com.webapplication.ss_app.repositories.interfaz;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.webapplication.ss_app.entity.AccountCredit;

public interface AccountCreditRepository extends JpaRepository<AccountCredit, Long> {

	Optional<AccountCredit> findByAccountId(Long accountId);
}
