package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.TransferStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.ProfileTransferDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileTransferRequest;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileTransferRequestRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.service.interfaz.ProfileTransferService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileTransferServiceImpl implements ProfileTransferService {

	private static final List<TransferStatus> OPEN_STATUSES = List.of(TransferStatus.PENDING,
			TransferStatus.ESCALATED);

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final ProfileTransferRequestRepository transferRepository;

	private final SubscriptionService subscriptionService;

	private final ModerationAuditService moderationAuditService;

	@Override
	@Transactional
	public ProfileTransferDto request(String email, Long profileId, String reason) {
		User requester = findUser(email);
		Account target = requester.getAccount();

		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));

		if (profile.getAccount().getIdAccount().equals(target.getIdAccount())) {
			throw new BusinessRuleException("This profile already belongs to your account");
		}
		if (profile.getOwnerIdentity() == null
				|| profile.getVerificationStatus() != VerificationStatus.VERIFIED) {
			throw new BusinessRuleException("Only verified profiles can be transferred");
		}
		if (transferRepository.existsByProfile_IdAndStatusIn(profileId, OPEN_STATUSES)) {
			throw new BusinessRuleException("There is already an open transfer request for this profile");
		}

		ProfileTransferRequest transfer = new ProfileTransferRequest();
		transfer.setProfile(profile);
		transfer.setFromAccount(profile.getAccount());
		transfer.setToAccount(target);
		transfer.setRequestedByEmail(email);
		transfer.setReason(isBlank(reason) ? null : reason.trim());
		transferRepository.save(transfer);

		moderationAuditService.record(email, "PROFILE_TRANSFER_REQUESTED", "PROFILE", String.valueOf(profileId),
				"To account " + target.getIdAccount());

		return toDto(transfer);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProfileTransferDto> getIncoming(String email) {
		User user = findUser(email);
		return transferRepository.findIncoming(user.getAccount().getIdAccount()).stream().map(this::toDto).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProfileTransferDto> getOutgoing(String email) {
		User user = findUser(email);
		return transferRepository.findOutgoing(user.getAccount().getIdAccount()).stream().map(this::toDto).toList();
	}

	@Override
	@Transactional
	public ProfileTransferDto decide(String email, Long id, boolean approved, String note) {
		User user = findUser(email);
		ProfileTransferRequest transfer = findTransfer(id);

		if (!transfer.getFromAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Transfer request not found: " + id);
		}
		if (transfer.getStatus() != TransferStatus.PENDING) {
			throw new BusinessRuleException("This transfer request is already resolved");
		}

		return resolve(transfer, approved, note, email);
	}

	@Override
	@Transactional
	public ProfileTransferDto escalate(String email, Long id, String reason) {
		User user = findUser(email);
		ProfileTransferRequest transfer = findTransfer(id);

		if (!transfer.getToAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Transfer request not found: " + id);
		}
		if (transfer.getStatus() != TransferStatus.REJECTED) {
			throw new BusinessRuleException("Only a rejected transfer request can be escalated");
		}

		transfer.setStatus(TransferStatus.ESCALATED);
		transfer.setResolvedAt(null);
		transfer.setResolvedBy(null);
		transfer.setResolutionNote(isBlank(reason) ? null : reason.trim());
		transferRepository.save(transfer);

		moderationAuditService.record(email, "PROFILE_TRANSFER_ESCALATED", "PROFILE",
				String.valueOf(transfer.getProfile().getId()), isBlank(reason) ? null : reason.trim());

		return toDto(transfer);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ProfileTransferDto> listForAdmin(TransferStatus status, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		return transferRepository.findForAdmin(status, PageRequest.of(safePage, safeSize)).map(this::toDto);
	}

	@Override
	@Transactional
	public ProfileTransferDto adminDecide(Long id, boolean approved, String note, String actor) {
		ProfileTransferRequest transfer = findTransfer(id);
		if (!transfer.getStatus().isOpen()) {
			throw new BusinessRuleException("This transfer request is already resolved");
		}
		return resolve(transfer, approved, note, actor);
	}

	private ProfileTransferDto resolve(ProfileTransferRequest transfer, boolean approved, String note,
			String actor) {
		if (approved) {
			Account target = transfer.getToAccount();
			int maxProfiles = subscriptionService.maxProfilesFor(target);
			long current = profileRepository.findByAccountIdWithPhotos(target.getIdAccount()).size();

			if (current >= maxProfiles) {
				throw new BusinessRuleException("The destination account has reached its profile limit");
			}

			Profile profile = transfer.getProfile();
			profile.setAccount(target);
			profile.setStatus(ProfileStatus.DRAFT);
			profileRepository.save(profile);
		}

		transfer.setStatus(approved ? TransferStatus.APPROVED : TransferStatus.REJECTED);
		transfer.setResolvedAt(Instant.now());
		transfer.setResolvedBy(actor);
		transfer.setResolutionNote(isBlank(note) ? null : note.trim());
		transferRepository.save(transfer);

		moderationAuditService.record(actor, approved ? "PROFILE_TRANSFER_APPROVED" : "PROFILE_TRANSFER_REJECTED",
				"PROFILE", String.valueOf(transfer.getProfile().getId()), isBlank(note) ? null : note.trim());

		return toDto(transfer);
	}

	private ProfileTransferRequest findTransfer(Long id) {
		return transferRepository.findByIdWithDetails(id)
				.orElseThrow(() -> new ResourceNotFoundException("Transfer request not found: " + id));
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}

	private ProfileTransferDto toDto(ProfileTransferRequest transfer) {
		Profile profile = transfer.getProfile();
		Account from = transfer.getFromAccount();
		Account to = transfer.getToAccount();

		return ProfileTransferDto.builder()
				.id(transfer.getId())
				.profileId(profile.getId())
				.profileName(profile.getProfileName())
				.fromAccountName(from.getUserName())
				.fromAccountEmail(from.getOwner() == null ? null : from.getOwner().getEmail())
				.toAccountName(to.getUserName())
				.toAccountEmail(to.getOwner() == null ? null : to.getOwner().getEmail())
				.requestedByEmail(transfer.getRequestedByEmail())
				.reason(transfer.getReason())
				.status(transfer.getStatus().name())
				.createdAt(transfer.getCreatedAt())
				.resolvedAt(transfer.getResolvedAt())
				.resolvedBy(transfer.getResolvedBy())
				.resolutionNote(transfer.getResolutionNote())
				.build();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
