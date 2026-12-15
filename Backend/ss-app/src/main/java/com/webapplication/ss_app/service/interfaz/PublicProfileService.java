package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.ZoneDto;

public interface PublicProfileService {

	PublicProfilePageDto search(String search, String city, String zone, Gender gender, Long serviceId,
			Long modalityId, int page, int size);

	PublicProfileDetailDto getById(Long id);

	PublicProfileDetailDto getBySlug(String slug);

	List<ZoneDto> getActiveZones();

	List<PublicSitemapEntryDto> getSitemapEntries();

	default String recordContact(Long id, String ip, String userAgent) {
		return recordContact(id, ip, userAgent, "WHATSAPP");
	}

	String recordContact(Long id, String ip, String userAgent, String channel);

	void recordView(Long id, String ip, String userAgent);
}
