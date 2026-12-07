package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.dtos.response.AdminPhotoModerationDto;

public interface AdminPhotoService {

	List<AdminPhotoModerationDto> getPhotos(ModerationStatus status);

	AdminPhotoModerationDto updateModeration(Long id, ModerationStatus status, String reason, String changedBy);
}
