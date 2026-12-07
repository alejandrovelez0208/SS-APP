package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VerificationDocumentDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long id;
	private String kind;
	private String contentType;
	private Long sizeBytes;
}
