package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicSiteConfigDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Map<String, String> settings;
	private List<BoostOptionDto> boostOptions;
}