package com.webapplication.ss_app.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.enums.AccountStatus;
import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.enums.VerificationStatus;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePhotoDto;
import com.webapplication.ss_app.dtos.response.PublicProfileSummaryDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublicProfileServiceImpl implements PublicProfileService {

	private final ProfileRepository profileRepository;

	@Override
	@Transactional(readOnly = true)
	public PublicProfilePageDto search(String search, String city, Gender gender, Long serviceId, Long modalityId,
			int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 24);
		String searchPattern = "%" + (search == null ? "" : search.trim().toLowerCase()) + "%";
		String cityFilter = city == null ? "" : city.trim();
		Long serviceFilter = serviceId == null ? -1L : serviceId;
		Long modalityFilter = modalityId == null ? -1L : modalityId;

		Page<Long> idsPage = profileRepository.findPublicProfileIds(ProfileStatus.ACTIVE,
				VerificationStatus.VERIFIED, AccountStatus.ACTIVE, searchPattern, cityFilter, gender, serviceFilter,
				modalityFilter, PageRequest.of(safePage, safeSize));

		List<Long> ids = idsPage.getContent();
		List<PublicProfileSummaryDto> content = List.of();

		if (!ids.isEmpty()) {
			List<Profile> profiles = profileRepository.findByIdsWithAccountAndPhotos(ids);
			Map<Long, Profile> profilesById = profiles.stream()
					.collect(Collectors.toMap(Profile::getId, Function.identity(), (first, ignored) -> first));

			content = ids.stream()
					.map(profilesById::get)
					.filter(Objects::nonNull)
					.map(this::toSummary)
					.toList();
		}

		return new PublicProfilePageDto(content, idsPage.getTotalElements(), idsPage.getTotalPages(), safePage,
				safeSize);
	}

	@Override
	@Transactional(readOnly = true)
	public java.util.List<Long> getPublicProfileIds() {
		return profileRepository.findPublicProfileIdsForSitemap(ProfileStatus.ACTIVE, VerificationStatus.VERIFIED,
				AccountStatus.ACTIVE);
	}

	@Override
	@Transactional(readOnly = true)
	public PublicProfileDetailDto getById(Long id) {		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		if (!isPublic(profile)) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}

		List<Catalog> services = profileRepository.findServicesByProfileId(id);
		List<Catalog> departures = profileRepository.findDeparturesByProfileId(id);
		List<Catalog> channels = profileRepository.findChannelsByProfileId(id);
		List<Catalog> modalities = profileRepository.findModalitiesByProfileId(id);

		return PublicProfileDetailDto.builder()
				.id(profile.getId())
				.profileName(profile.getProfileName())
				.headline(profile.getHeadline())
				.aboutShort(profile.getAboutShort())
				.aboutLong(profile.getAboutLong())
				.age(profile.getAge())
				.city(profile.getCity())
				.country(profile.getCountry())
				.hairColor(profile.getHairColor())
				.heightCm(profile.getHeightCm())
				.weightKg(profile.getWeightKg())
				.orientation(profile.getOrientation())
				.phoneCountryCode(profile.getPhoneCountryCode())
				.phoneNumber(profile.getPhoneNumber())
				.website(profile.getWebsite())
				.basicRate(profile.getBasicRate())
				.currency(profile.getCurrency())
				.availableAllDay(profile.isAvailableAllDay())
				.scheduleFrom(profile.getScheduleFrom())
				.scheduleTo(profile.getScheduleTo())
				.services(namesOf(services))
				.departures(namesOf(departures))
				.channels(namesOf(channels))
				.modalities(namesOf(modalities))
				.photos(visiblePhotos(profile).stream().map(this::toPhoto).toList())
				.build();
	}

	private PublicProfileSummaryDto toSummary(Profile profile) {
		List<ProfilePhoto> photos = visiblePhotos(profile);
		ProfilePhoto cover = photos.stream().filter(ProfilePhoto::isPrimaryPhoto).findFirst()
				.orElse(photos.isEmpty() ? null : photos.get(0));

		return PublicProfileSummaryDto.builder()
				.id(profile.getId())
				.profileName(profile.getProfileName())
				.headline(profile.getHeadline())
				.age(profile.getAge())
				.city(profile.getCity())
				.country(profile.getCountry())
				.coverUrl(cover == null ? null : cover.getUrl())
				.basicRate(profile.getBasicRate())
				.currency(profile.getCurrency())
				.verified(true)
				.build();
	}

	private PublicProfilePhotoDto toPhoto(ProfilePhoto photo) {
		return PublicProfilePhotoDto.builder()
				.id(photo.getId())
				.url(photo.getUrl())
				.cover(photo.isPrimaryPhoto())
				.sortOrder(photo.getSortOrder())
				.build();
	}

	private List<String> namesOf(List<Catalog> catalogs) {
		return catalogs.stream().map(Catalog::getName).toList();
	}

	private List<ProfilePhoto> visiblePhotos(Profile profile) {
		if (profile.getPhotos() == null) {
			return List.of();
		}
		return profile.getPhotos().stream()
				.filter(photo -> photo.getModerationStatus() == ModerationStatus.APPROVED)
				.filter(photo -> photo.getVisibility() == PhotoVisibility.PUBLIC)
				.toList();
	}

	private boolean isPublic(Profile profile) {
		Account account = profile.getAccount();
		return profile.getStatus() == ProfileStatus.ACTIVE
				&& profile.getVerificationStatus() == VerificationStatus.VERIFIED
				&& account != null
				&& account.getStatus() == AccountStatus.ACTIVE
				&& account.getOwner() != null
				&& account.getOwner().isEnabled();
	}
}
