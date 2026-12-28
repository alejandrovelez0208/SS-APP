package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.enums.Gender;
import com.webapplication.ss_app.dtos.response.PublicProfileDetailDto;
import com.webapplication.ss_app.dtos.response.PublicProfilePageDto;
import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.ZoneDto;

public interface PublicProfileService {

	PublicProfilePageDto search(String search, String city, String zone, Gender gender, Long serviceId,
			Long modalityId, boolean availableNow, int page, int size);

	com.webapplication.ss_app.dtos.response.AvailableNowDto setAvailableNow(String email, Long id, boolean active);

	PublicProfileDetailDto getById(Long id);

	PublicProfileDetailDto getBySlug(String slug);

	PublicProfileDetailDto getPreview(String email, Long id);

	List<ZoneDto> getActiveZones();

	List<PublicSitemapEntryDto> getSitemapEntries();

	default String recordContact(Long id, String ip, String userAgent) {
		return recordContact(id, ip, userAgent, "WHATSAPP");
	}

	String recordContact(Long id, String ip, String userAgent, String channel);

	default String recordContact(Long id, String ip, String userAgent, String channel, String viewerEmail) {
		return recordContact(id, ip, userAgent, channel);
	}

	void recordView(Long id, String ip, String userAgent);

	default void recordView(Long id, String ip, String userAgent, String viewerEmail) {
		recordView(id, ip, userAgent);
	}
}
