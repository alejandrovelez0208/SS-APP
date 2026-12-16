package com.webapplication.ss_app.service.interfaz;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileResponse;

import java.util.List;

public interface ProfileService {

	ProfileResponse getMyProfile(String email);

	List<ProfileResponse> getMyProfiles(String email);

	ProfileResponse getOwnedProfile(String email, Long id);

	ProfileResponse createProfile(String email, String profileName);

	ProfileResponse updateMyProfile(String email, ProfileUpdateRequest request);

	ProfileResponse updateProfile(String email, Long id, ProfileUpdateRequest request);

	ProfileResponse completeMyProfile(String email);

	ProfileResponse completeProfile(String email, Long id);

	ProfileResponse updateMyProfileStatus(String email, ProfileStatus status);

	ProfileResponse updateProfileStatus(String email, Long id, ProfileStatus status);

	ProfileResponse addMyPhoto(String email, MultipartFile file);

	ProfileResponse addPhoto(String email, Long id, MultipartFile file);

	ProfileResponse removeMyPhoto(String email, Long photoId);

	ProfileResponse removePhoto(String email, Long id, Long photoId);

	ProfileResponse setMyPhotoCover(String email, Long photoId);

	ProfileResponse setPhotoCover(String email, Long id, Long photoId);
}
