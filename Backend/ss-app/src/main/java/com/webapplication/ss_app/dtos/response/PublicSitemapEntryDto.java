package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicSitemapEntryDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String slug;
	private Long id;
	private String zoneSlug;
	private String citySlug;
	private Instant updatedAt;
}
