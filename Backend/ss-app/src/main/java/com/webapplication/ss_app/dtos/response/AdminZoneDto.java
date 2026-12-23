package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminZoneDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String slug;
	private String name;
	private String city;
	private String citySlug;
	private boolean active;
	private String seoTitle;
	private String seoDescription;
	private String introText;
	private long profileCount;
}
