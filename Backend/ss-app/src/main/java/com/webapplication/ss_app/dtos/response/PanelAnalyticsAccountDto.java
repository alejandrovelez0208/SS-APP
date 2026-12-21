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
public class PanelAnalyticsAccountDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean analyticsEnabled;
	private int periodDays;
	private long views;
	private long uniqueViews;
	private long contactClicks;
	private double contactRate;
	private long previousViews;
	private long previousContactClicks;
	private Double viewsChangePercent;
	private Double contactClicksChangePercent;
	private List<ProfileSummary> profiles;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class ProfileSummary implements Serializable {

		private static final long serialVersionUID = 1L;

		private int rank;
		private Long profileId;
		private String profileName;
		private boolean visible;
		private String zoneSlug;
		private Integer zonePosition;
		private long zoneTotal;
		private long views;
		private long uniqueViews;
		private long contactClicks;
		private double contactRate;
		private boolean benchmarkAvailable;
		private Double benchmarkAverageClicks;
		private boolean boostActive;
	}
}
