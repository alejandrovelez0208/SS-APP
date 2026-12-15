package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.BoostDto;
import com.webapplication.ss_app.entity.AccountCredit;
import com.webapplication.ss_app.entity.CreditTransaction;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileBoost;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountCreditRepository;
import com.webapplication.ss_app.repositories.interfaz.CreditTransactionRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileBoostRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BoostService {

	private static final int BOOST_7_DAYS_CREDITS = 1;

	private static final int BOOST_30_DAYS_CREDITS = 3;

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final AccountCreditRepository creditRepository;

	private final CreditTransactionRepository transactionRepository;

	private final ProfileBoostRepository boostRepository;

	@Transactional
	public BoostDto purchase(String email, Long profileId, int days) {
		if (days != 7 && days != 30) {
			throw new BusinessRuleException("Boost duration must be 7 or 30 days");
		}
		int cost = days == 30 ? BOOST_30_DAYS_CREDITS : BOOST_7_DAYS_CREDITS;

		User user = findUser(email);
		Long accountId = user.getAccount().getIdAccount();
		Profile profile = profileRepository.findById(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

		if (!profile.getAccount().getIdAccount().equals(accountId)) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}

		AccountCredit credit = creditRepository.findByAccountId(accountId).orElse(null);
		if (credit == null || credit.getBalance() < cost) {
			throw new BusinessRuleException("Not enough credits");
		}

		credit.setBalance(credit.getBalance() - cost);
		creditRepository.save(credit);

		CreditTransaction transaction = new CreditTransaction();
		transaction.setAccountId(accountId);
		transaction.setDelta(-cost);
		transaction.setReason("BOOST");
		transaction.setReference("profile:" + profileId);
		transactionRepository.save(transaction);

		Instant now = Instant.now();
		Instant base = profile.getFeaturedUntil() != null && profile.getFeaturedUntil().isAfter(now)
				? profile.getFeaturedUntil()
				: now;
		Instant endsAt = base.plus(days, ChronoUnit.DAYS);
		profile.setFeaturedUntil(endsAt);
		profileRepository.save(profile);

		ProfileBoost boost = new ProfileBoost();
		boost.setProfileId(profileId);
		boost.setAccountId(accountId);
		boost.setStartsAt(now);
		boost.setEndsAt(endsAt);
		boost.setSource("PURCHASE");
		boostRepository.save(boost);

		return toDto(boost, profile.getProfileName(), now);
	}

	@Transactional(readOnly = true)
	public List<BoostDto> myBoosts(String email) {
		User user = findUser(email);
		Instant now = Instant.now();

		return boostRepository.findByAccountIdOrderByCreatedAtDesc(user.getAccount().getIdAccount()).stream()
				.map(boost -> toDto(boost,
						profileRepository.findById(boost.getProfileId())
								.map(Profile::getProfileName).orElse(null),
						now))
				.toList();
	}

	private BoostDto toDto(ProfileBoost boost, String profileName, Instant now) {
		return BoostDto.builder()
				.id(boost.getId())
				.profileId(boost.getProfileId())
				.profileName(profileName)
				.startsAt(boost.getStartsAt())
				.endsAt(boost.getEndsAt())
				.active(boost.getEndsAt().isAfter(now))
				.source(boost.getSource())
				.build();
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}
}
