package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;
import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegalDocumentDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String slug;
	private String title;
	private String body;
	private String version;
	private boolean active;
	private Instant updatedAt;
}