package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PanelAdListDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String planName;
	private int activeLimit;
	private long activeCount;
	private int draftLimit;
	private long draftCount;
	private boolean canCreate;
	private String createBlockedReason;
	private boolean analyticsEnabled;
	private List<AdListItemDto> ads;

	@Data
	@Builder
	public static class AdListItemDto implements Serializable {

		private static final long serialVersionUID = 1L;

		private AdResponseDto ad;
		private long viewsLast30Days;
		private long contactClicksLast30Days;
	}
}
