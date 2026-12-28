package com.webapplication.ss_app.dtos.response;

import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminTodayDto {
	private long pendingOrders;
	private long pendingReports;
	private long urgentReports;
	private long pendingPhotos;
	private long pendingVideos;
	private long pendingVerifications;
	private long pendingListings;
	private long stuckAccounts;
	private List<StuckAccountDto> stuck;

	@Data
	@Builder
	public static class StuckAccountDto {
		private Long accountId;
		private String userName;
		private String lastStep;
	}
}
