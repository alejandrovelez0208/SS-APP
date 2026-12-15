package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.CreditPackDto;
import com.webapplication.ss_app.dtos.response.CreditSummaryDto;
import com.webapplication.ss_app.entity.AccountCredit;
import com.webapplication.ss_app.entity.CreditTransaction;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountCreditRepository;
import com.webapplication.ss_app.repositories.interfaz.CreditPackRepository;
import com.webapplication.ss_app.repositories.interfaz.CreditTransactionRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreditService {

	private final AccountCreditRepository creditRepository;

	private final CreditTransactionRepository transactionRepository;

	private final CreditPackRepository packRepository;

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public CreditSummaryDto summary(String email) {
		User user = findUser(email);
		return creditRepository.findByAccountId(user.getAccount().getIdAccount())
				.map(credit -> CreditSummaryDto.builder().balance(credit.getBalance())
						.updatedAt(credit.getUpdatedAt()).build())
				.orElseGet(() -> CreditSummaryDto.builder().balance(0).build());
	}

	@Transactional(readOnly = true)
	public List<CreditPackDto> packs() {
		return packRepository.findByActiveTrueOrderByPriceCopAsc().stream()
				.map(pack -> CreditPackDto.builder().id(pack.getId()).credits(pack.getCredits())
						.priceCop(pack.getPriceCop()).build())
				.toList();
	}

	@Transactional
	public CreditSummaryDto grant(Long accountId, int credits, String reason, String actor) {
		return apply(accountId, credits, "ADMIN", reason == null ? actor : reason);
	}

	/**
	 * Acredita saldo con un motivo explícito (garantía, promo, ajuste).
	 */
	@Transactional
	public CreditSummaryDto credit(Long accountId, int credits, String reason, String reference) {
		return apply(accountId, credits, reason, reference);
	}

	private CreditSummaryDto apply(Long accountId, int credits, String reason, String reference) {
		if (credits == 0) {
			throw new BusinessRuleException("Credits must be different from zero");
		}

		AccountCredit credit = creditRepository.findByAccountId(accountId).orElseGet(() -> {
			AccountCredit created = new AccountCredit();
			created.setAccountId(accountId);
			created.setBalance(0);
			return created;
		});

		int next = credit.getBalance() + credits;
		if (next < 0) {
			throw new BusinessRuleException("The balance cannot be negative");
		}

		credit.setBalance(next);
		creditRepository.save(credit);

		CreditTransaction transaction = new CreditTransaction();
		transaction.setAccountId(accountId);
		transaction.setDelta(credits);
		transaction.setReason(reason);
		transaction.setReference(reference);
		transactionRepository.save(transaction);

		return CreditSummaryDto.builder().balance(credit.getBalance()).updatedAt(credit.getUpdatedAt()).build();
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}
}
