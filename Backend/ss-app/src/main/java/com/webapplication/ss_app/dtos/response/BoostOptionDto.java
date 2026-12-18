package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BoostOptionDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private int days;
	private int credits;
	private String label;
	private int sortOrder;
	private boolean active;
}