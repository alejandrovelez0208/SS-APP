package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PanelAnalyticsOverviewDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long profileId;
	private String zoneSlug;
	private boolean visible;
	private Integer zonePosition;
	private long zoneTotal;
	private long viewsLast30Days;
	private long uniqueViewsLast30Days;
	private long contactClicksLast30Days;
	private double contactRate;
	private long previousViews;
	private long previousContactClicks;
	private Double viewsChangePercent;
	private Double contactClicksChangePercent;
	private Double benchmarkAverageClicks;
	private int benchmarkProfileCount;
	private boolean benchmarkAvailable;
	private int periodDays;
	private List<DailyPoint> dailySeries;
	private List<DemandSlot> weekdayDemand;
	private List<DemandSlot> hourDemand;
	private List<AdMetric> ads;
	private BoostImpact boostImpact;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class DailyPoint implements Serializable {

		private static final long serialVersionUID = 1L;

		private String date;
		private long views;
		private long uniqueViews;
		private long contactClicks;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class DemandSlot implements Serializable {

		private static final long serialVersionUID = 1L;

		private int slot;
		private long views;
		private long contactClicks;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class AdMetric implements Serializable {

		private static final long serialVersionUID = 1L;

		private Long adId;
		private String title;
		private String status;
		private long views;
		private long uniqueViews;
		private long contactClicks;
		private double contactRate;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class BoostImpact implements Serializable {

		private static final long serialVersionUID = 1L;

		private boolean active;
		private double boostedDays;
		private long boostedViews;
		private long boostedContactClicks;
		private Double boostedViewsPerDay;
		private Double nonBoostedViewsPerDay;
	}
}
