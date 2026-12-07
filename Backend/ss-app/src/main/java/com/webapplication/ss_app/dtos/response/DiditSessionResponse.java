package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DiditSessionResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	@JsonProperty("session_id")
	private String sessionId;

	private String url;

	private String status;
}
