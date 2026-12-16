package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.Orientation;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdResponseDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private Long profileId;
	private String title;
	private String slug;
	private String status;
	private String city;
	private String zoneSlug;
	private String summary;
	private String description;
	private BigDecimal priceFrom;
	private String currency;
	private boolean availableAllDay;
	private LocalTime scheduleFrom;
	private LocalTime scheduleTo;
	private Long coverPhotoId;
	private String coverUrl;
	private Instant publishedAt;
	private Instant featuredUntil;
	private Instant availableNowUntil;
	private String moderationReason;
	private Instant createdAt;
	private Instant updatedAt;
	private List<Long> photoIds;
	private Set<Long> serviceIds;
	private Set<Long> modalityIds;
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private Orientation orientation;
	private Integer bustCm;
	private Integer waistCm;
	private Integer hipsCm;
	private int completion;
	private List<AdCompletionStepDto> completionSteps;
}
