package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PanelAnalyticsOverviewDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long profileId;
	private String zoneSlug;
	private boolean visible;
	private Integer zonePosition;
	private long zoneTotal;
	private long viewsLast30Days;
	private long contactClicksLast30Days;
	private Double benchmarkAverageClicks;
	private int benchmarkProfileCount;
	private boolean benchmarkAvailable;
	private int periodDays;
}
