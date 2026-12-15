package com.webapplication.ss_app.service.impl;

import java.io.IOException;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.CatalogType;
import com.webapplication.ss_app.dtos.enums.AccountType;
import com.webapplication.ss_app.dtos.enums.MediaType;
import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.enums.PhotoVisibility;
import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfilePhotoResponse;
import com.webapplication.ss_app.dtos.response.ProfileResponse;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.ProfilePhoto;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.CatalogRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;
import com.webapplication.ss_app.repositories.interfaz.ZoneRepository;
import com.webapplication.ss_app.service.interfaz.ProfileService;
import com.webapplication.ss_app.service.interfaz.SubscriptionService;
import com.webapplication.ss_app.util.ImageRules;
import com.webapplication.ss_app.util.ProfileCompleteness;
import com.webapplication.ss_app.util.Slugs;
import com.webapplication.ss_app.util.TextModeration;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

	private final UserRepository userRepository;

	private final ProfileRepository profileRepository;

	private final CatalogRepository catalogRepository;

	private final R2Service r2Service;

	private final SubscriptionService subscriptionService;

	private final ZoneRepository zoneRepository;

	@Override
	@Transactional(readOnly = true)
	public ProfileResponse getMyProfile(String email) {
		return toResponse(findProfile(email));
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProfileResponse> getMyProfiles(String email) {
		User user = findUser(email);
		return profileRepository.findByAccountIdWithPhotos(user.getAccount().getIdAccount()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	@Transactional
	public ProfileResponse createProfile(String email, String profileName) {
		User user = findUser(email);
		var account = user.getAccount();

		TextModeration.validate("Profile name", profileName);

		if (account.getType() != AccountType.AGENCY) {
			throw new BusinessRuleException("Only agency accounts can create multiple profiles");
		}

		long current = profileRepository.findByAccountIdWithPhotos(account.getIdAccount()).size();
		int maxProfiles = subscriptionService.maxProfilesFor(account);

		if (current >= maxProfiles) {
			throw new BusinessRuleException("Your plan allows up to " + maxProfiles + " profiles");
		}

		Profile profile = new Profile();
		profile.setAccount(account);
		profile.setProfileName(profileName.trim());
		profile.setStatus(ProfileStatus.DRAFT);
		profile.setCity("Medellín");

		Profile saved = profileRepository.save(profile);
		ensureProfileSlug(saved);
		return toResponse(profileRepository.save(saved));
	}

	@Override
	@Transactional
	public ProfileResponse updateMyProfile(String email, ProfileUpdateRequest request) {
		Profile profile = findProfile(email);

		TextModeration.validateProfileText(request.getProfileName(), request.getHeadline(), request.getAboutShort(),
				request.getAboutLong());

		applyScalarFields(profile, request);
		applyCatalogSelections(profile, request);

		if (profile.getCompletedAt() == null && ProfileCompleteness.isComplete(profile)) {
			profile.setCompletedAt(Instant.now());
		}

		return toResponse(profileRepository.save(profile));
	}

	@Override
	@Transactional
	public ProfileResponse completeMyProfile(String email) {
		User user = findUser(email);
		ensureAccountActive(user);
		Profile profile = findProfile(user);

		validateReadyToComplete(profile);

		profile.setCompletedAt(Instant.now());
		profile.setStatus(user.isEmailVerified() ? ProfileStatus.ACTIVE : ProfileStatus.DRAFT);

		return toResponse(profileRepository.save(profile));
	}

	@Override
	@Transactional
	public ProfileResponse addMyPhoto(String email, MultipartFile file) {
		Profile profile = findProfile(email);

		ImageRules.validate(file);
		if (profile.getPhotos().size() >= 10) {
			throw new BusinessRuleException("A profile can have at most 10 photos");
		}

		String storageKey;
		try {
			storageKey = r2Service.uploadFile(file);
		} catch (IOException exception) {
			throw new BusinessRuleException("Could not upload the photo");
		}

		ProfilePhoto photo = new ProfilePhoto();
		photo.setProfile(profile);
		photo.setUrl("/api/images/" + storageKey);
		photo.setStorageKey(storageKey);
		photo.setMediaType(MediaType.IMAGE);
		photo.setSortOrder(profile.getPhotos().size());
		photo.setPrimaryPhoto(profile.getPhotos().isEmpty());
		photo.setVisibility(PhotoVisibility.PUBLIC);
		photo.setModerationStatus(ModerationStatus.PENDING);

		profile.getPhotos().add(photo);
		profileRepository.save(profile);

		return toResponse(profile);
	}

	@Override
	@Transactional
	public ProfileResponse removeMyPhoto(String email, Long photoId) {
		Profile profile = findProfile(email);
		ProfilePhoto photo = findPhoto(profile, photoId);
		String storageKey = photo.getStorageKey();

		profile.getPhotos().remove(photo);
		normalizePhotos(profile);
		profileRepository.save(profile);

		try {
			r2Service.deleteFile(storageKey);
		} catch (Exception ignored) {
			// La foto ya se desvinculó; un fallo de R2 no debe bloquear al usuario.
		}

		return toResponse(profile);
	}

	@Override
	@Transactional
	public ProfileResponse setMyPhotoCover(String email, Long photoId) {
		Profile profile = findProfile(email);
		findPhoto(profile, photoId);

		for (ProfilePhoto photo : profile.getPhotos()) {
			photo.setPrimaryPhoto(photo.getId().equals(photoId));
		}

		profileRepository.save(profile);
		return toResponse(profile);
	}

	@Override
	@Transactional
	public ProfileResponse updateProfile(String email, Long id, ProfileUpdateRequest request) {
		Profile profile = findOwnedProfile(email, id);

		TextModeration.validateProfileText(request.getProfileName(), request.getHeadline(), request.getAboutShort(),
				request.getAboutLong());

		applyScalarFields(profile, request);
		applyCatalogSelections(profile, request);

		if (profile.getCompletedAt() == null && ProfileCompleteness.isComplete(profile)) {
			profile.setCompletedAt(Instant.now());
		}

		return toResponse(profileRepository.save(profile));
	}

	@Override
	@Transactional
	public ProfileResponse completeProfile(String email, Long id) {
		User user = findUser(email);
		ensureAccountActive(user);
		Profile profile = findOwnedProfile(email, id);

		validateReadyToComplete(profile);

		profile.setCompletedAt(Instant.now());
		profile.setStatus(user.isEmailVerified() ? ProfileStatus.ACTIVE : ProfileStatus.DRAFT);

		return toResponse(profileRepository.save(profile));
	}

	@Override
	@Transactional
	public ProfileResponse updateProfileStatus(String email, Long id, ProfileStatus status) {
		User user = findUser(email);
		ensureAccountActive(user);
		Profile profile = findOwnedProfile(email, id);

		if (status != ProfileStatus.ACTIVE && status != ProfileStatus.PAUSED) {
			throw new BusinessRuleException("Only ACTIVE or PAUSED status is allowed");
		}

		profile.setStatus(status);
		if (profile.getCompletedAt() == null && ProfileCompleteness.isComplete(profile)) {
			profile.setCompletedAt(Instant.now());
		}
		return toResponse(profileRepository.save(profile));
	}

	@Override
	@Transactional
	public ProfileResponse addPhoto(String email, Long id, MultipartFile file) {
		Profile profile = findOwnedProfile(email, id);

		ImageRules.validate(file);
		if (profile.getPhotos().size() >= 10) {
			throw new BusinessRuleException("A profile can have at most 10 photos");
		}

		String storageKey;
		try {
			storageKey = r2Service.uploadFile(file);
		} catch (IOException exception) {
			throw new BusinessRuleException("Could not upload the photo");
		}

		ProfilePhoto photo = new ProfilePhoto();
		photo.setProfile(profile);
		photo.setUrl("/api/images/" + storageKey);
		photo.setStorageKey(storageKey);
		photo.setMediaType(MediaType.IMAGE);
		photo.setSortOrder(profile.getPhotos().size());
		photo.setPrimaryPhoto(profile.getPhotos().isEmpty());
		photo.setVisibility(PhotoVisibility.PUBLIC);
		photo.setModerationStatus(ModerationStatus.PENDING);

		profile.getPhotos().add(photo);
		profileRepository.save(profile);

		return toResponse(profile);
	}

	@Override
	@Transactional
	public ProfileResponse removePhoto(String email, Long id, Long photoId) {
		Profile profile = findOwnedProfile(email, id);
		ProfilePhoto photo = findPhoto(profile, photoId);
		String storageKey = photo.getStorageKey();

		profile.getPhotos().remove(photo);
		normalizePhotos(profile);
		profileRepository.save(profile);

		try {
			r2Service.deleteFile(storageKey);
		} catch (Exception ignored) {
			// La foto ya se desvinculó; un fallo de R2 no debe bloquear al usuario.
		}

		return toResponse(profile);
	}

	@Override
	@Transactional
	public ProfileResponse setPhotoCover(String email, Long id, Long photoId) {
		Profile profile = findOwnedProfile(email, id);
		findPhoto(profile, photoId);

		for (ProfilePhoto photo : profile.getPhotos()) {
			photo.setPrimaryPhoto(photo.getId().equals(photoId));
		}

		profileRepository.save(profile);
		return toResponse(profile);
	}

	private Profile findOwnedProfile(String email, Long id) {
		User user = findUser(email);
		Profile profile = profileRepository.findByIdWithAccountAndPhotos(id)
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + id));

		if (!profile.getAccount().getIdAccount().equals(user.getAccount().getIdAccount())) {
			throw new ResourceNotFoundException("Profile not found: " + id);
		}

		return profile;
	}

	private ProfilePhoto findPhoto(Profile profile, Long photoId) {
		return profile.getPhotos().stream()
				.filter(photo -> Objects.equals(photo.getId(), photoId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Photo not found: " + photoId));
	}

	private void normalizePhotos(Profile profile) {
		List<ProfilePhoto> photos = profile.getPhotos();

		for (int index = 0; index < photos.size(); index++) {
			photos.get(index).setSortOrder(index);
		}

		if (!photos.isEmpty() && photos.stream().noneMatch(ProfilePhoto::isPrimaryPhoto)) {
			photos.get(0).setPrimaryPhoto(true);
		}
	}

	private void applyScalarFields(Profile profile, ProfileUpdateRequest request) {
		if (request.getProfileName() != null) {
			profile.setProfileName(request.getProfileName().trim());
		}
		if (request.getGender() != null) {
			profile.setGender(request.getGender());
		}
		if (request.getAge() != null) {
			profile.setAge(request.getAge());
		}
		if (request.getHairColor() != null) {
			profile.setHairColor(request.getHairColor());
		}
		if (request.getHeightCm() != null) {
			profile.setHeightCm(request.getHeightCm());
		}
		if (request.getWeightKg() != null) {
			profile.setWeightKg(request.getWeightKg());
		}
		if (request.getOrientation() != null) {
			profile.setOrientation(request.getOrientation());
		}
		if (request.getCountry() != null) {
			profile.setCountry(request.getCountry().isBlank() ? null : request.getCountry().trim());
		}
		if (request.getCity() != null) {
			String city = request.getCity().isBlank() ? "Medellín" : request.getCity().trim();

			if (!catalogRepository.existsByCatalogTypeAndNameIgnoreCaseAndActiveTrue(CatalogType.CITY, city)) {
				throw new BusinessRuleException("City is not available: " + city);
			}

			profile.setCity(city);
		}
		if (request.getZoneSlug() != null) {
			String zoneSlug = request.getZoneSlug().trim();
			if (zoneSlug.isEmpty()) {
				profile.setZoneSlug(null);
			} else {
				if (zoneRepository.findBySlugAndActiveTrue(zoneSlug).isEmpty()) {
					throw new BusinessRuleException("Zone is not available: " + zoneSlug);
				}
				profile.setZoneSlug(zoneSlug);
			}
		}
		if (request.getPhoneCountryCode() != null) {
			profile.setPhoneCountryCode(request.getPhoneCountryCode());
		}
		if (request.getPhoneNumber() != null) {
			profile.setPhoneNumber(request.getPhoneNumber());
		}
		if (request.getAvailableAllDay() != null) {
			profile.setAvailableAllDay(request.getAvailableAllDay());
		}
		if (request.getScheduleFrom() != null) {
			profile.setScheduleFrom(request.getScheduleFrom());
		}
		if (request.getScheduleTo() != null) {
			profile.setScheduleTo(request.getScheduleTo());
		}
		if (request.getWebsite() != null) {
			profile.setWebsite(request.getWebsite());
		}
		if (request.getBasicRate() != null) {
			profile.setBasicRate(request.getBasicRate());
		}
		if (request.getCurrency() != null) {
			profile.setCurrency(request.getCurrency());
		}

		if (request.getHeadline() != null) {
			profile.setHeadline(request.getHeadline().trim());
		}
		if (request.getAboutShort() != null) {
			profile.setAboutShort(request.getAboutShort().trim());
		}
		if (request.getAboutLong() != null) {
			profile.setAboutLong(request.getAboutLong().trim());
		}
		if (request.getBustCm() != null) {
			profile.setBustCm(request.getBustCm());
		}
		if (request.getWaistCm() != null) {
			profile.setWaistCm(request.getWaistCm());
		}
		if (request.getHipsCm() != null) {
			profile.setHipsCm(request.getHipsCm());
		}

		ensureProfileSlug(profile);
	}

	private void ensureProfileSlug(Profile profile) {
		if (profile.getProfileSlug() == null || profile.getProfileSlug().isBlank()) {
			profile.setProfileSlug(Slugs.profileSlug(profile.getProfileName(), profile.getId()));
		}
	}

	private void applyCatalogSelections(Profile profile, ProfileUpdateRequest request) {
		if (request.getServiceIds() != null) {
			profile.setServices(resolveCatalogs(request.getServiceIds(), CatalogType.SERVICE));
		}
		if (request.getDepartureIds() != null) {
			profile.setDepartures(resolveCatalogs(request.getDepartureIds(), CatalogType.TRAVEL));
		}
		if (request.getChannelIds() != null) {
			profile.setChannels(resolveCatalogs(request.getChannelIds(), CatalogType.CHANNEL));
		}
		if (request.getModalityIds() != null) {
			profile.setModalities(resolveCatalogs(request.getModalityIds(), CatalogType.MODALITY));
		}
	}

	private Set<Catalog> resolveCatalogs(Set<Long> ids, CatalogType expected) {
		if (ids.isEmpty()) {
			return new HashSet<>();
		}

		List<Catalog> found = catalogRepository.findAllById(ids);

		if (found.size() != ids.size()) {
			throw new ResourceNotFoundException("Some catalog items were not found");
		}

		for (Catalog catalog : found) {
			if (catalog.getCatalogType() != expected) {
				throw new BusinessRuleException("Catalog item '" + catalog.getName() + "' is not of type " + expected);
			}
			if (!Boolean.TRUE.equals(catalog.getActive())) {
				throw new BusinessRuleException("Catalog item '" + catalog.getName() + "' is inactive");
			}
		}

		return new HashSet<>(found);
	}

	private void validateReadyToComplete(Profile profile) {
		List<String> missing = new java.util.ArrayList<>();

		require(profile.getProfileName(), "profile name", missing);
		require(profile.getGender(), "gender", missing);
		require(profile.getAge(), "age", missing);
		require(profile.getHeightCm(), "height", missing);
		require(profile.getWeightKg(), "weight", missing);
		require(profile.getOrientation(), "orientation", missing);
		require(profile.getCountry(), "origin country", missing);
		require(profile.getCity(), "base city", missing);
		require(profile.getPhoneNumber(), "phone number", missing);
		require(profile.getBasicRate(), "basic rate", missing);

		if (profile.getServices() == null || profile.getServices().isEmpty()) {
			missing.add("at least one service");
		}
		if (profile.getChannels() == null || profile.getChannels().isEmpty()) {
			missing.add("at least one contact channel");
		}

		if (!missing.isEmpty()) {
			throw new BusinessRuleException("Profile is not complete: " + String.join(", ", missing));
		}
	}

	private void require(Object value, String label, List<String> missing) {
		if (Objects.isNull(value) || (value instanceof String text && text.isBlank())) {
			missing.add(label);
		}
	}

	private Profile findProfile(String email) {
		return findProfile(findUser(email));
	}

	private Profile findProfile(User user) {
		return profileRepository.findFirstByAccount_IdAccount(user.getAccount().getIdAccount())
				.orElseThrow(() -> new ResourceNotFoundException("Profile not found for this account"));
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}

	/**
	 * Una cuenta suspendida no puede activar ni publicar perfiles. Los perfiles
	 * quedan congelados sin perder su estado, para que al reactivar la cuenta
	 * vuelvan a estar disponibles.
	 */
	private void ensureAccountActive(User user) {
		if (user.getAccount() == null
				|| user.getAccount().getStatus() != com.webapplication.ss_app.dtos.enums.AccountStatus.ACTIVE) {
			throw new BusinessRuleException("Your account is suspended. Contact support.");
		}
	}

	private ProfileResponse toResponse(Profile profile) {
		return ProfileResponse.builder().id(profile.getId()).profileName(profile.getProfileName())
				.slug(profile.getProfileSlug()).zoneSlug(profile.getZoneSlug())
				.gender(profile.getGender()).age(profile.getAge()).hairColor(profile.getHairColor())
				.heightCm(profile.getHeightCm()).weightKg(profile.getWeightKg()).orientation(profile.getOrientation())
				.country(profile.getCountry()).city(profile.getCity()).phoneCountryCode(profile.getPhoneCountryCode())
				.phoneNumber(profile.getPhoneNumber()).availableAllDay(profile.isAvailableAllDay())
				.scheduleFrom(profile.getScheduleFrom()).scheduleTo(profile.getScheduleTo())
				.website(profile.getWebsite()).basicRate(profile.getBasicRate()).currency(profile.getCurrency())
				.serviceIds(idsOf(profile.getServices())).departureIds(idsOf(profile.getDepartures()))
				.channelIds(idsOf(profile.getChannels())).modalityIds(idsOf(profile.getModalities()))
				.status(profile.getStatus()).verificationStatus(profile.getVerificationStatus())
				.completedAt(profile.getCompletedAt()).updatedAt(profile.getUpdatedAt())
				.complete(ProfileCompleteness.isComplete(profile)).headline(profile.getHeadline())
				.aboutShort(profile.getAboutShort()).aboutLong(profile.getAboutLong()).bustCm(profile.getBustCm())
				.waistCm(profile.getWaistCm()).hipsCm(profile.getHipsCm())
				.photos(profile.getPhotos() == null ? List.of()
						: profile.getPhotos().stream().map(this::toPhotoResponse).toList())
				.build();
	}

	private ProfilePhotoResponse toPhotoResponse(ProfilePhoto photo) {
		return ProfilePhotoResponse.builder().id(photo.getId()).url(photo.getUrl())
				.cover(photo.isPrimaryPhoto()).sortOrder(photo.getSortOrder())
				.moderationStatus(photo.getModerationStatus()).visibility(photo.getVisibility())
				.rejectionReason(photo.getRejectionReason()).build();
	}

	private Set<Long> idsOf(Set<Catalog> catalogs) {
		if (catalogs == null) {
			return Collections.emptySet();
		}
		return catalogs.stream().map(Catalog::getId).collect(java.util.stream.Collectors.toSet());
	}

	@Override
	@Transactional
	public ProfileResponse updateMyProfileStatus(String email, ProfileStatus status) {
		User user = findUser(email);
		ensureAccountActive(user);
		Profile profile = findProfile(user);

		if (status != ProfileStatus.ACTIVE && status != ProfileStatus.PAUSED) {
			throw new BusinessRuleException("Only ACTIVE or PAUSED status is allowed");
		}

		profile.setStatus(status);
		if (profile.getCompletedAt() == null && ProfileCompleteness.isComplete(profile)) {
			profile.setCompletedAt(Instant.now());
		}
		return toResponse(profileRepository.save(profile));
	}
}
