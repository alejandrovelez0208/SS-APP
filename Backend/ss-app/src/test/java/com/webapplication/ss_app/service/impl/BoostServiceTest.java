package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webapplication.ss_app.dtos.response.BoostDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.AccountCredit;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.BoostOption;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileBoost;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.repositories.interfaz.AccountCreditRepository;
import com.webapplication.ss_app.repositories.interfaz.AdRepository;
import com.webapplication.ss_app.repositories.interfaz.BoostOptionRepository;
import com.webapplication.ss_app.repositories.interfaz.CreditTransactionRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileBoostRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
class BoostServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdRepository adRepository;
	@Mock
	private AccountCreditRepository creditRepository;
	@Mock
	private CreditTransactionRepository transactionRepository;
	@Mock
	private ProfileBoostRepository boostRepository;
	@Mock
	private BoostOptionRepository boostOptionRepository;

	private BoostService service;
	private User user;
	private Profile profile;
	private AccountCredit credit;
	private Ad ad;

	@BeforeEach
	void setUp() {
		service = new BoostService(userRepository, profileRepository, adRepository, creditRepository,
				transactionRepository, boostRepository, boostOptionRepository);
		Account account = new Account();
		account.setIdAccount(10L);
		user = new User();
		user.setEmail("ava@test.com");
		user.setAccount(account);
		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(account);
		profile.setProfileName("Ava");
		ad = new Ad();
		ad.setId(5L);
		ad.setProfile(profile);
		credit = new AccountCredit();
		credit.setAccountId(10L);
		credit.setBalance(5);
	}

	@Test
	void purchasesABoostAndDeductsCredits() {
		when(boostOptionRepository.findByDaysAndActiveTrue(7)).thenReturn(Optional.of(option(7, 1)));
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findById(2L)).thenReturn(Optional.of(profile));
		when(adRepository.findByProfile_IdOrderByUpdatedAtDesc(2L)).thenReturn(List.of(ad));
		when(creditRepository.findByAccountId(10L)).thenReturn(Optional.of(credit));
		when(creditRepository.save(any(AccountCredit.class))).thenReturn(credit);
		when(adRepository.saveAll(any())).thenReturn(List.of(ad));
		when(boostRepository.save(any(ProfileBoost.class))).thenAnswer(invocation -> {
			ProfileBoost boost = invocation.getArgument(0);
			boost.setId(1L);
			return boost;
		});

		BoostDto response = service.purchase("ava@test.com", 2L, 7);

		assertEquals(4, credit.getBalance());
		assertNotNull(ad.getFeaturedUntil());
		assertEquals(2L, response.getProfileId());
		verify(transactionRepository).save(any());
	}

	@Test
	void rejectsBoostsWithoutEnoughCredits() {
		when(boostOptionRepository.findByDaysAndActiveTrue(30)).thenReturn(Optional.of(option(30, 3)));
		credit.setBalance(0);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(user));
		when(profileRepository.findById(2L)).thenReturn(Optional.of(profile));
		when(creditRepository.findByAccountId(10L)).thenReturn(Optional.of(credit));

		assertThrows(BusinessRuleException.class, () -> service.purchase("ava@test.com", 2L, 30));
		verify(boostRepository, never()).save(any());
	}

	@Test
	void rejectsInvalidDurations() {
		assertThrows(BusinessRuleException.class, () -> service.purchase("ava@test.com", 2L, 15));
	}

	private BoostOption option(int days, int credits) {
		BoostOption option = new BoostOption();
		option.setDays(days);
		option.setCredits(credits);
		option.setLabel(days + " days");
		option.setActive(true);
		return option;
	}
}
