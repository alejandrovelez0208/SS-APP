package com.webapplication.ss_app.service.interfaz;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;

public interface PublicProfileService {

	PublicProfilePageDto search(String search, String city, Gender gender, Long serviceId, Long modalityId,
			int page, int size);

	PublicProfileDetailDto getById(Long id);

	java.util.List<Long> getPublicProfileIds();
}
