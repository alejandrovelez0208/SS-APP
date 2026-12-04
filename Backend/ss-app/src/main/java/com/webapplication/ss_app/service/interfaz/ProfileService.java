package com.webapplication.ss_app.service.interfaz;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.enums.ProfileStatus;
import com.webapplication.ss_app.dtos.request.ProfileUpdateRequest;
import com.webapplication.ss_app.dtos.response.ProfileResponse;

import java.util.List;

public interface ProfileService {

	ProfileResponse getMyProfile(String email);

	List<ProfileResponse> getMyProfiles(String email);

	ProfileResponse createProfile(String email, String profileName);

	ProfileResponse updateMyProfile(String email, ProfileUpdateRequest request);

	ProfileResponse completeMyProfile(String email);

	ProfileResponse updateMyProfileStatus(String email, ProfileStatus status);

	ProfileResponse addMyPhoto(String email, MultipartFile file);

	ProfileResponse removeMyPhoto(String email, Long photoId);

	ProfileResponse setMyPhotoCover(String email, Long photoId);
}
