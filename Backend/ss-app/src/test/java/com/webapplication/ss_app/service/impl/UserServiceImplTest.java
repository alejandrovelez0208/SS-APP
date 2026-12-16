package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.EmailService;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private PasswordEncoder passwordEncoder;
	@Mock
	private EmailService emailService;
	@Mock
	private AccountRepository accountRepository;
	@Mock
	private ProfileRepository profileRepository;
	@Mock
	private AdService adService;

	@InjectMocks
	private UserServiceImpl service;

	@Test
	void blockingAccountPausesAllItsActiveAdsAndUnblockingDoesNotResumeThem() {
		Account account = new Account();
		account.setIdAccount(10L);
		User user = new User();
		user.setIdUsers(1L);
		user.setEmail("owner@test.com");
		user.setAccount(account);
		user.setEnabled(true);
		when(userRepository.findWithAccountById(1L)).thenReturn(Optional.of(user));
		when(userRepository.save(any(User.class))).thenReturn(user);

		service.updateStatus(1L, false);

		assertFalse(user.isEnabled());
		verify(adService).pauseAllForAccount(10L);

		org.mockito.Mockito.clearInvocations(adService);
		service.updateStatus(1L, true);

		assertTrue(user.isEnabled());
		verify(adService, never()).resume(any(), any());
	}
}
