package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import com.webapplication.ss_app.dtos.enums.PlanCode;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PlanDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private PlanCode code;
	private String name;
	private long monthlyPriceCop;
	private int maxProfiles;
	private int includedBoosts;
}
