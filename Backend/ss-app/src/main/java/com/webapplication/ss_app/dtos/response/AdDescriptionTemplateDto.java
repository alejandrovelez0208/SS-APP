package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdDescriptionTemplateDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String title;
	private String summary;
	private String description;
	private int sortOrder;
	private boolean active;
}