package com.webapplication.ss_app.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class VerificationDocumentContent {

	private byte[] content;

	private String contentType;
}
