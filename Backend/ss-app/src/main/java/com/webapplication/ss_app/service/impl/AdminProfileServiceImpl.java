package com.webapplication.ss_app.service.impl;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.AdminProfileDetailDto;
import com.webapplication.ss_app.dtos.response.AdminProfileOverviewDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePageDto;
import com.webapplication.ss_app.dtos.response.AdminProfilePhotoDto;
import com.webapplication.ss_app.dtos.response.AdminProfileStatusAuditDto;
import com.webapplication.ss_app.dtos.response.AdminProfileSummaryDto;
import com.webapplication.ss_app.dtos.response.AdminProfileVerificationAuditDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.ProfileStatusAudit;
import com.webapplication.ss_app.entity.ProfileVerificationAudit;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.InvalidProfileStatusException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileStatusAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileVerificationAuditRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository.ProfileCollectionCounts;
import com.webapplication.ss_app.service.interfaz.AdminProfileService;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminProfileServiceImpl implements AdminProfileService {

	private final ProfileRepository profileRepository;

	private final ProfileStatusAuditRepository statusAuditRepository;

	private final ProfileVerificationAuditRepository verificationAuditRepository;

	private final ModerationAuditService moderationAuditService;

	@Override
	@Transactional(readOnly = true)
	public List<AdminProfileSummaryDto> getAllProfiles(String search, AccountType accountType, ProfileStatus status,
			VerificationStatus verificationStatus) {
		String normalizedSearch = search == null ? "" : search.trim().toLowerCase();
		String searchPattern = "%" + normalizedSearch + "%";

		List<Profile> profiles = profileRepository.findAllForAdmin(searchPattern, accountType, status,
				verificationStatus);

		if (profiles.isEmpty()) {
			return List.of();
		}

		Map<Long, Profile> uniqueProfiles = new LinkedHashMap<>();
		for (Profile profile : profiles) {
			uniqueProfiles.putIfAbsent(profile.getId(), profile);
		}

		List<Long> profileIds = uniqueProfiles.keySet().stream().toList();
		Map<Long, ProfileCollectionCounts> countsByProfile = profileRepository.countServicesAndChannels(profileIds)
				.stream()
				.collect(Collectors.toMap(ProfileCollectionCounts::getProfileId, Function.identity()));

		return uniqueProfiles.values().stream()
				.map(profile -> toSummary(profile, countsByProfile.get(profile.getId())))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public AdminProfilePageDto getProfilesPage(String search, AccountType accountType, ProfileStatus status,
			VerificationStatus verificationStatus, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 50);

		String normalizedSearch = search == null ? "" : search.trim().toLowerCase();
		String searchPattern = "%" + normalizedSearch + "%";

		Page<Long> idsPage = profileRepository.findAdminProfileIds(searchPattern, accountType, status,
				verificationStatus, PageRequest.of(safePage, safeSize));

		List<Long> ids = idsPage.getContent();
		List<AdminProfileSummaryDto> content = List.of();

		if (!ids.isEmpty()) {
			List<Profile> profiles = profileRepository.findByIdsWithAccountAndPhotos(ids);
			Map<Long, Profile> profilesById = profiles.stream()
					.collect(Collectors.toMap(Profile::getId, Function.identity(), (first, ignored) -> first));
			Map<Long, ProfileCollectionCounts> countsByProfile = profileRepository.countServicesAndChannels(ids)
					.stream()
					.collect(Collectors.toMap(ProfileCollectionCounts::getProfileId, Function.identity()));

			content = ids.stream()
					.map(profilesById::get)
					.filter(Objects::nonNull)
					.map(profile -> toSummary(profile, countsByProfile.get(profile.getId())))
					.toList();
		}

		return new AdminProfilePageDto(content, idsPage.getTotalElements(), idsPage.getTotalPages(), safePage,
				safeSize, buildOverview());
	}

	private AdminProfileOverviewDto buildOverview() {
		long total = 0;
		long active = 0;
		long paused = 0;
		long inactive = 0;
		long draft = 0;

		for (Object[] row : profileRepository.countProfilesByStatus()) {
			ProfileStatus profileStatus = (ProfileStatus) row[0];
			long count = ((Number) row[1]).longValue();
			total += count;

			switch (profileStatus) {
				case ACTIVE -> active = count;
				case PAUSED -> paused = count;
				case INACTIVE -> inactive = count;
				case DRAFT -> draft = count;
			}
		}

		return new AdminProfileOverviewDto(total, active, paused, inactive, draft);
	}

	@Override
	@Transactional(readOnly = true)
	public AdminProfileDetailDto getById(Long id) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		List<Catalog> services = profileRepository.findServicesByProfileId(id);
		List<Catalog> departures = profileRepository.findDeparturesByProfileId(id);
		List<Catalog> channels = profileRepository.findChannelsByProfileId(id);
		List<Catalog> modalities = profileRepository.findModalitiesByProfileId(id);

		int photosCount = profile.getPhotos() == null ? 0 : profile.getPhotos().size();

		AdminProfileDetailDto dto = new AdminProfileDetailDto();
		fillSummaryFields(dto, profile, photosCount, services.size(), channels.size());

		dto.setHairColor(profile.getHairColor());
		dto.setHeightCm(profile.getHeightCm());
		dto.setWeightKg(profile.getWeightKg());
		dto.setOrientation(profile.getOrientation());
		dto.setPhoneCountryCode(profile.getPhoneCountryCode());
		dto.setPhoneNumber(profile.getPhoneNumber());
		dto.setWebsite(profile.getWebsite());
		dto.setBasicRate(profile.getBasicRate());
		dto.setCurrency(profile.getCurrency());
		dto.setAvailableAllDay(profile.isAvailableAllDay());
		dto.setScheduleFrom(profile.getScheduleFrom());
		dto.setScheduleTo(profile.getScheduleTo());
		dto.setServices(namesOf(services));
		dto.setDepartures(namesOf(departures));
		dto.setChannels(namesOf(channels));
		dto.setModalities(namesOf(modalities));
		dto.setPhotos(profile.getPhotos() == null ? List.of()
				: profile.getPhotos().stream().map(this::toPhotoDto).toList());

		return dto;
	}

	@Override
	@Transactional
	public AdminProfileSummaryDto updateStatus(Long id, ProfileStatus status, String reason, String changedBy) {
		if (status != ProfileStatus.ACTIVE && status != ProfileStatus.PAUSED && status != ProfileStatus.INACTIVE) {
			throw new InvalidProfileStatusException("Only ACTIVE, PAUSED or INACTIVE are allowed");
		}

		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		ProfileStatus previousStatus = profile.getStatus();

		if (previousStatus == status) {
			return toSummary(profile, countsFor(id));
		}

		validateTransition(profile, status);

		profile.setStatus(status);
		profileRepository.save(profile);

		statusAuditRepository.save(ProfileStatusAudit.builder()
				.profile(profile)
				.changedBy(changedBy)
				.previousStatus(previousStatus)
				.newStatus(status)
				.reason(isBlank(reason) ? null : reason.trim())
				.build());

		moderationAuditService.record(changedBy, "PROFILE_STATUS", "PROFILE", String.valueOf(id),
				previousStatus + " -> " + status);

		return toSummary(profile, countsFor(id));
	}

	@Override
	@Transactional(readOnly = true)
	public List<AdminProfileStatusAuditDto> getStatusHistory(Long id) {
		if (!profileRepository.existsById(id)) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}

		return statusAuditRepository.findByProfile_IdOrderByChangedAtDesc(id).stream()
				.map(this::toStatusAuditDto)
				.toList();
	}

	private AdminProfileStatusAuditDto toStatusAuditDto(ProfileStatusAudit audit) {
		return AdminProfileStatusAuditDto.builder()
				.id(audit.getId())
				.changedBy(audit.getChangedBy())
				.previousStatus(audit.getPreviousStatus())
				.newStatus(audit.getNewStatus())
				.reason(audit.getReason())
				.changedAt(audit.getChangedAt())
				.build();
	}

	@Override
	@Transactional
	public AdminProfileSummaryDto updatePhotosVerification(Long id, boolean verified, String changedBy) {
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		profile.setPhotosVerifiedAt(verified ? java.time.Instant.now() : null);
		if (profile.getPhotos() != null) {
			for (ProfilePhoto photo : profile.getPhotos()) {
				boolean mark = verified
						&& photo.getModerationStatus() == com.webapplication.ss_app.dtos.enums.ModerationStatus.APPROVED
						&& photo.getVisibility() == com.webapplication.ss_app.dtos.enums.PhotoVisibility.PUBLIC;
				photo.setPhotosVerified(mark);
			}
		}
		profileRepository.save(profile);

		moderationAuditService.record(changedBy,
				verified ? "PROFILE_PHOTOS_VERIFIED" : "PROFILE_PHOTOS_UNVERIFIED", "PROFILE",
				String.valueOf(id), null);

		return toSummary(profile, countsFor(id));
	}

	@Override
	@Transactional
	public AdminProfileSummaryDto updateVerification(Long id, VerificationStatus status, String reason,
			String changedBy) {
		if (status != VerificationStatus.VERIFIED && status != VerificationStatus.REJECTED) {
			throw new BusinessRuleException("Only VERIFIED or REJECTED verification statuses are allowed");
		}

		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		VerificationStatus previousStatus = profile.getVerificationStatus();

		if (previousStatus == status) {
			return toSummary(profile, countsFor(id));
		}

		profile.setVerificationStatus(status);

		if (status == VerificationStatus.REJECTED
				&& (profile.getStatus() == ProfileStatus.ACTIVE || profile.getStatus() == ProfileStatus.PAUSED)) {
			profile.setStatus(ProfileStatus.INACTIVE);
		}

		profileRepository.save(profile);

		verificationAuditRepository.save(ProfileVerificationAudit.builder()
				.profile(profile)
				.changedBy(changedBy)
				.previousStatus(previousStatus)
				.newStatus(status)
				.reason(isBlank(reason) ? null : reason.trim())
				.build());

		moderationAuditService.record(changedBy, "PROFILE_VERIFICATION", "PROFILE", String.valueOf(id),
				previousStatus + " -> " + status);

		return toSummary(profile, countsFor(id));
	}

	@Override
	@Transactional(readOnly = true)
	public List<AdminProfileVerificationAuditDto> getVerificationHistory(Long id) {
		if (!profileRepository.existsById(id)) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}

		return verificationAuditRepository.findByProfile_IdOrderByChangedAtDesc(id).stream()
				.map(this::toVerificationAuditDto)
				.toList();
	}

	private AdminProfileVerificationAuditDto toVerificationAuditDto(ProfileVerificationAudit audit) {
		return AdminProfileVerificationAuditDto.builder()
				.id(audit.getId())
				.changedBy(audit.getChangedBy())
				.previousStatus(audit.getPreviousStatus())
				.newStatus(audit.getNewStatus())
				.reason(audit.getReason())
				.changedAt(audit.getChangedAt())
				.build();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private ProfileCollectionCounts countsFor(Long id) {
		return profileRepository.countServicesAndChannels(List.of(id)).stream().findFirst().orElse(null);
	}

	private void validateTransition(Profile profile, ProfileStatus target) {
		ProfileStatus current = profile.getStatus();

		switch (target) {
			case PAUSED -> {
				if (current != ProfileStatus.ACTIVE) {
					throw new BusinessRuleException("Only ACTIVE profiles can be paused.");
				}
			}
			case ACTIVE -> {
				if (current == ProfileStatus.INACTIVE) {
					if (profile.getVerificationStatus() == VerificationStatus.REJECTED) {
						throw new BusinessRuleException("A rejected profile cannot be reactivated.");
					}
					if (profile.getCompletedAt() == null) {
						throw new BusinessRuleException("An incomplete profile cannot be reactivated.");
					}
				} else if (current == ProfileStatus.DRAFT) {
					if (profile.getCompletedAt() == null) {
						throw new BusinessRuleException("An incomplete profile cannot be activated.");
					}
					if (profile.getVerificationStatus() != VerificationStatus.VERIFIED) {
						throw new BusinessRuleException("A profile must be verified before it can be activated.");
					}
				} else if (current != ProfileStatus.PAUSED) {
					throw new BusinessRuleException("Only PAUSED, INACTIVE or DRAFT profiles can be activated.");
				}
			}
			case INACTIVE -> {
				if (current != ProfileStatus.ACTIVE && current != ProfileStatus.PAUSED) {
					throw new BusinessRuleException("Only ACTIVE or PAUSED profiles can be deactivated.");
				}
			}
			default -> throw new InvalidProfileStatusException("Only ACTIVE, PAUSED or INACTIVE are allowed");
		}
	}

	private AdminProfileSummaryDto toSummary(Profile profile, ProfileCollectionCounts counts) {
		int photosCount = profile.getPhotos() == null ? 0 : profile.getPhotos().size();
		long servicesCount = counts == null ? 0 : counts.getServicesCount();
		long channelsCount = counts == null ? 0 : counts.getChannelsCount();

		AdminProfileSummaryDto dto = new AdminProfileSummaryDto();
		fillSummaryFields(dto, profile, photosCount, servicesCount, channelsCount);
		return dto;
	}

	private void fillSummaryFields(AdminProfileSummaryDto dto, Profile profile, int photosCount, long servicesCount,
			long channelsCount) {
		Account account = profile.getAccount();
		User owner = account.getOwner();

		dto.setId(profile.getId());
		dto.setProfileName(profile.getProfileName());
		dto.setHeadline(profile.getHeadline());
		dto.setGender(profile.getGender());
		dto.setAge(profile.getAge());
		dto.setCity(profile.getCity());
		dto.setCountry(profile.getCountry());
		dto.setStatus(profile.getStatus());
		dto.setVerificationStatus(profile.getVerificationStatus());
		dto.setCreatedAt(profile.getCreatedAt());
		dto.setUpdatedAt(profile.getUpdatedAt());

		dto.setAccountId(account.getIdAccount());
		dto.setAccountName(account.getUserName());
		dto.setAccountType(account.getType());
		dto.setAccountStatus(account.getStatus());

		if (owner != null) {
			dto.setAccountEmail(owner.getEmail());
			dto.setAccountEnabled(owner.isEnabled());
		}

		dto.setPhotosCount(photosCount);
		dto.setCompletion(calculateCompletion(profile, photosCount, servicesCount, channelsCount));
		dto.setComplete(profile.getCompletedAt() != null);
	}

	private List<String> namesOf(List<Catalog> catalogs) {
		return catalogs.stream().map(Catalog::getName).toList();
	}

	private AdminProfilePhotoDto toPhotoDto(ProfilePhoto photo) {
		AdminProfilePhotoDto dto = new AdminProfilePhotoDto();
		dto.setId(photo.getId());
		dto.setUrl(photo.getUrl());
		dto.setPrimaryPhoto(photo.isPrimaryPhoto());
		dto.setSortOrder(photo.getSortOrder());
		dto.setVisibility(photo.getVisibility());
		dto.setModerationStatus(photo.getModerationStatus());
		return dto;
	}

	private int calculateCompletion(Profile profile, int photosCount, long servicesCount, long channelsCount) {
		int percent = 0;

		if (isNotBlank(profile.getProfileName())
				&& profile.getGender() != null
				&& profile.getAge() != null
				&& profile.getAge() >= 18
				&& isNotBlank(profile.getCity())
				&& isNotBlank(profile.getCountry())) {
			percent += 20;
		}

		if (photosCount >= 3) {
			percent += 20;
		}

		if (isNotBlank(profile.getAboutShort()) && isNotBlank(profile.getAboutLong())) {
			percent += 15;
		}

		if (profile.getBasicRate() != null
				&& profile.getBasicRate().compareTo(BigDecimal.ZERO) > 0) {
			percent += 15;
		}

		if (servicesCount >= 1) {
			percent += 10;
		}

		if (profile.isAvailableAllDay()
				|| (profile.getScheduleFrom() != null && profile.getScheduleTo() != null)) {
			percent += 10;
		}

		if (isNotBlank(profile.getPhoneNumber()) && channelsCount >= 1) {
			percent += 10;
		}

		return percent;
	}

	private boolean isNotBlank(String value) {
		return value != null && !value.isBlank();
	}
}
