package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PublicVideoDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String url;
	private double durationSeconds;
}
