package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminProfileBulkResultDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<Long> succeeded = new ArrayList<>();
	private List<AdminProfileBulkFailureDto> failed = new ArrayList<>();

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class AdminProfileBulkFailureDto implements Serializable {

		private static final long serialVersionUID = 1L;

		private Long id;
		private String reason;
	}
}
