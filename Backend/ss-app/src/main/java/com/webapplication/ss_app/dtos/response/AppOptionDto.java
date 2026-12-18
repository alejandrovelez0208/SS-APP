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
public class AppOptionDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String groupCode;
	private String optionValue;
	private String label;
	private String description;
	private String imageUrl;
	private String icon;
	private int sortOrder;
	private boolean active;
}