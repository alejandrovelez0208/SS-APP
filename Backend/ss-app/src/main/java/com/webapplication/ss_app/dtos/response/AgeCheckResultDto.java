package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgeCheckResultDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String result;
	private Double age;
	private Double livenessScore;
	private String providerStatus;
	private List<String> warnings;
}
