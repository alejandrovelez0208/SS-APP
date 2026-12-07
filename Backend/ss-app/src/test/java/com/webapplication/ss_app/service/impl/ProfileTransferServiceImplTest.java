package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.TransferStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.ProfileTransferDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileTransferRequest;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.entity.VerifiedIdentity;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileTransferRequestRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

@ExtendWith(MockitoExtension.class)
class ProfileTransferServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private ProfileTransferRequestRepository transferRepository;

	@Mock
	private SubscriptionService subscriptionService;

	@Mock
	private ModerationAuditService moderationAuditService;

	private ProfileTransferServiceImpl service;

	private Account fromAccount;
	private Account toAccount;
	private User requester;
	private Profile profile;

	@BeforeEach
	void setUp() {
		service = new ProfileTransferServiceImpl(userRepository, profileRepository, transferRepository,
				subscriptionService, moderationAuditService);

		fromAccount = account(10L, "Old studio", "old@test.com");
		toAccount = account(20L, "Ava", "ava@test.com");

		requester = new User();
		requester.setEmail("ava@test.com");
		requester.setAccount(toAccount);

		profile = new Profile();
		profile.setId(2L);
		profile.setAccount(fromAccount);
		profile.setProfileName("Ava");
		profile.setVerificationStatus(VerificationStatus.VERIFIED);
		profile.setStatus(ProfileStatus.ACTIVE);
		profile.setOwnerIdentity(new VerifiedIdentity());
	}

	@Test
	void cannotRequestATransferForYourOwnProfile() {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		profile.setAccount(toAccount);
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));

		assertThrows(BusinessRuleException.class, () -> service.request("ava@test.com", 2L, "move"));
	}

	@Test
	void cannotTransferAnUnverifiedProfile() {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		profile.setVerificationStatus(VerificationStatus.PENDING);
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));

		assertThrows(BusinessRuleException.class, () -> service.request("ava@test.com", 2L, "move"));
		verify(transferRepository, never()).save(any());
	}

	@Test
	void createsAnOpenTransferRequest() {
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		when(profileRepository.findByIdWithAccountAndPhotos(2L)).thenReturn(Optional.of(profile));
		when(transferRepository.existsByProfile_IdAndStatusIn(2L,
				List.of(TransferStatus.PENDING, TransferStatus.ESCALATED))).thenReturn(false);
		when(transferRepository.save(any(ProfileTransferRequest.class))).thenAnswer(inv -> {
			ProfileTransferRequest transfer = inv.getArgument(0);
			transfer.setId(9L);
			return transfer;
		});

		ProfileTransferDto response = service.request("ava@test.com", 2L, " New studio ");

		assertEquals(9L, response.getId());
		assertEquals("PENDING", response.getStatus());
		assertEquals("New studio", response.getReason());
		verify(moderationAuditService).record("ava@test.com", "PROFILE_TRANSFER_REQUESTED", "PROFILE", "2",
				"To account 20");
	}

	@Test
	void approvingMovesTheProfileAndLeavesItInDraft() {
		ProfileTransferRequest transfer = transfer(TransferStatus.PENDING);
		when(userRepository.findByEmail("old@test.com")).thenReturn(Optional.of(ownerUser(fromAccount)));
		when(transferRepository.findByIdWithDetails(9L)).thenReturn(Optional.of(transfer));
		when(subscriptionService.maxProfilesFor(toAccount)).thenReturn(3);
		when(profileRepository.findByAccountIdWithPhotos(20L)).thenReturn(List.of());
		when(profileRepository.save(any(Profile.class))).thenReturn(profile);
		when(transferRepository.save(any(ProfileTransferRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.decide("old@test.com", 9L, true, "ok");

		assertEquals(toAccount, profile.getAccount());
		assertEquals(ProfileStatus.DRAFT, profile.getStatus());
		assertEquals(TransferStatus.APPROVED, transfer.getStatus());
	}

	@Test
	void onlyTheCurrentManagerCanDecide() {
		ProfileTransferRequest transfer = transfer(TransferStatus.PENDING);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		when(transferRepository.findByIdWithDetails(9L)).thenReturn(Optional.of(transfer));

		assertThrows(ResourceNotFoundException.class, () -> service.decide("ava@test.com", 9L, true, null));
	}

	@Test
	void rejectingLeavesTheProfileWhereItIs() {
		ProfileTransferRequest transfer = transfer(TransferStatus.PENDING);
		when(userRepository.findByEmail("old@test.com")).thenReturn(Optional.of(ownerUser(fromAccount)));
		when(transferRepository.findByIdWithDetails(9L)).thenReturn(Optional.of(transfer));
		when(transferRepository.save(any(ProfileTransferRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		service.decide("old@test.com", 9L, false, "Not allowed");

		assertEquals(fromAccount, profile.getAccount());
		assertEquals(TransferStatus.REJECTED, transfer.getStatus());
		verify(profileRepository, never()).save(any());
	}

	@Test
	void onlyRejectedRequestsCanBeEscalated() {
		ProfileTransferRequest transfer = transfer(TransferStatus.PENDING);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		when(transferRepository.findByIdWithDetails(9L)).thenReturn(Optional.of(transfer));

		assertThrows(BusinessRuleException.class, () -> service.escalate("ava@test.com", 9L, "please"));
	}

	@Test
	void escalationFlagsTheRequestForSupport() {
		ProfileTransferRequest transfer = transfer(TransferStatus.REJECTED);
		when(userRepository.findByEmail("ava@test.com")).thenReturn(Optional.of(requester));
		when(transferRepository.findByIdWithDetails(9L)).thenReturn(Optional.of(transfer));
		when(transferRepository.save(any(ProfileTransferRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		ProfileTransferDto response = service.escalate("ava@test.com", 9L, "She works with me now");

		assertEquals("ESCALATED", response.getStatus());
		verify(moderationAuditService).record("ava@test.com", "PROFILE_TRANSFER_ESCALATED", "PROFILE", "2",
				"She works with me now");
	}

	private ProfileTransferRequest transfer(TransferStatus status) {
		ProfileTransferRequest transfer = new ProfileTransferRequest();
		transfer.setId(9L);
		transfer.setProfile(profile);
		transfer.setFromAccount(fromAccount);
		transfer.setToAccount(toAccount);
		transfer.setRequestedByEmail("ava@test.com");
		transfer.setStatus(status);
		return transfer;
	}

	private Account account(Long id, String name, String email) {
		Account account = new Account();
		account.setIdAccount(id);
		account.setUserName(name);
		account.setStatus(AccountStatus.ACTIVE);
		account.setOwner(ownerUser(account));
		account.getOwner().setEmail(email);
		return account;
	}

	private User ownerUser(Account account) {
		User user = new User();
		user.setAccount(account);
		user.setEmail(account.getOwner() == null ? null : account.getOwner().getEmail());
		return user;
	}
}
