package com.webapplication.ss_app.service.impl;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.response.AdminPhotoModerationDto;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfilePhotoRepository;
import com.webapplication.ss_app.service.interfaz.AdminPhotoService;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminPhotoServiceImpl implements AdminPhotoService {

	private final ProfilePhotoRepository profilePhotoRepository;

	private final ModerationAuditService moderationAuditService;

	@Override
	@Transactional(readOnly = true)
	public List<AdminPhotoModerationDto> getPhotos(ModerationStatus status) {
		List<ProfilePhoto> photos = status == null
				? profilePhotoRepository.findAll(Sort.by(Sort.Direction.ASC, "createdAt"))
				: profilePhotoRepository.findByModerationStatusOrderByCreatedAtAsc(status);

		return photos.stream().map(this::toDto).toList();
	}

	@Override
	@Transactional
	public AdminPhotoModerationDto updateModeration(Long id, ModerationStatus status, String reason,
			String changedBy) {
		if (status == ModerationStatus.PENDING) {
			throw new BusinessRuleException("Moderation must be APPROVED or REJECTED");
		}

		ProfilePhoto photo = profilePhotoRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Photo not found: " + id));

		photo.setModerationStatus(status);
		photo.setRejectionReason(status == ModerationStatus.REJECTED ? reason : null);
		boolean profilePhotosVerified = photo.getProfile() != null
				&& photo.getProfile().getPhotosVerifiedAt() != null;
		photo.setPhotosVerified(status == ModerationStatus.APPROVED && profilePhotosVerified);

		AdminPhotoModerationDto dto = toDto(profilePhotoRepository.save(photo));
		moderationAuditService.record(changedBy, "PHOTO_MODERATION", "PHOTO", String.valueOf(id),
				status + (reason == null || reason.isBlank() ? "" : ": " + reason));
		return dto;
	}

	private AdminPhotoModerationDto toDto(ProfilePhoto photo) {
		return AdminPhotoModerationDto.builder()
				.id(photo.getId())
				.profileId(photo.getProfile().getId())
				.profileName(photo.getProfile().getProfileName())
				.url(photo.getUrl())
				.moderationStatus(photo.getModerationStatus())
				.rejectionReason(photo.getRejectionReason())
				.createdAt(photo.getCreatedAt())
				.build();
	}
}
