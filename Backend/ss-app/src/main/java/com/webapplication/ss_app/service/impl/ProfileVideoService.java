package com.webapplication.ss_app.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.request.ProfileVideoResponseDto;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfileVideo;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVideoRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;
import com.webapplication.ss_app.util.VideoRules;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileVideoService {

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final ProfileVideoRepository videoRepository;

	private final R2Service r2Service;

	private final ModerationAuditService moderationAuditService;

	@Value("${app.video.max-bytes:15000000}")
	private long maxBytes;

	@Value("${app.video.max-duration-seconds:10}")
	private double maxDurationSeconds;

	@Transactional
	public ProfileVideoResponseDto upload(String email, Long profileId, MultipartFile file) {
		User user = findUser(email);
		Profile profile = findOwnedProfile(user, profileId);
		double duration = VideoRules.validate(file, maxBytes, maxDurationSeconds);

		String storageKey;
		try {
			storageKey = r2Service.uploadFile(file);
		} catch (Exception exception) {
			throw new BusinessRuleException("Could not upload the video");
		}

		for (ProfileVideo previous : videoRepository.findByProfile_IdOrderByCreatedAtDesc(profileId)) {
			try {
				r2Service.deleteFile(previous.getStorageKey());
			} catch (Exception ignored) {
				// La limpieza del archivo anterior no debe bloquear la subida.
			}
			videoRepository.delete(previous);
		}

		ProfileVideo video = new ProfileVideo();
		video.setProfile(profile);
		video.setUrl("/api/images/" + storageKey);
		video.setStorageKey(storageKey);
		video.setDurationSeconds(duration);
		video.setSizeBytes(file.getSize());
		video.setModerationStatus(ModerationStatus.PENDING);
		videoRepository.save(video);

		moderationAuditService.record(email, "PROFILE_VIDEO_UPLOADED", "PROFILE", String.valueOf(profileId),
				"duration=" + Math.round(duration) + "s");
		return toDto(video, true);
	}

	@Transactional
	public void delete(String email, Long profileId, Long videoId) {
		User user = findUser(email);
		findOwnedProfile(user, profileId);
		ProfileVideo video = videoRepository.findById(videoId)
				.filter(item -> item.getProfile() != null
						&& Objects.equals(item.getProfile().getId(), profileId))
				.orElseThrow(() -> new ResourceNotFoundException("Video not found: " + videoId));
		try {
			r2Service.deleteFile(video.getStorageKey());
		} catch (Exception ignored) {
			// noop
		}
		videoRepository.delete(video);
	}

	@Transactional(readOnly = true)
	public List<ProfileVideoResponseDto> listForAdmin(ModerationStatus status) {
		List<ProfileVideo> videos = status == null
				? videoRepository.findAll()
				: videoRepository.findByModerationStatusOrderByCreatedAtAsc(status);
		return videos.stream().map(video -> toDto(video, true)).toList();
	}

	@Transactional
	public ProfileVideoResponseDto moderate(Long id, ModerationStatus status, String reason, String changedBy) {
		if (status != ModerationStatus.APPROVED && status != ModerationStatus.REJECTED) {
			throw new BusinessRuleException("Moderation must be APPROVED or REJECTED");
		}
		ProfileVideo video = videoRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Video not found: " + id));
		video.setModerationStatus(status);
		video.setRejectionReason(status == ModerationStatus.REJECTED ? reason : null);
		ProfileVideo saved = videoRepository.save(video);
		moderationAuditService.record(changedBy, "VIDEO_MODERATION", "VIDEO", String.valueOf(id),
				status + (reason == null || reason.isBlank() ? "" : ": " + reason));
		return toDto(saved, true);
	}

	private ProfileVideoResponseDto toDto(ProfileVideo video, boolean includeProfile) {
		Profile profile = video.getProfile();
		return ProfileVideoResponseDto.builder()
				.id(video.getId())
				.profileId(includeProfile && profile != null ? profile.getId() : null)
				.profileName(includeProfile && profile != null ? profile.getProfileName() : null)
				.url(video.getUrl())
				.moderationStatus(video.getModerationStatus().name())
				.rejectionReason(video.getRejectionReason())
				.durationSeconds(video.getDurationSeconds())
				.sizeBytes(video.getSizeBytes())
				.createdAt(video.getCreatedAt())
				.build();
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}

	private Profile findOwnedProfile(User user, Long profileId) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(profileId)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + profileId));
		if (profile.getAccount() == null || user.getAccount() == null
				|| !profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + profileId);
		}
		return profile;
	}
}
