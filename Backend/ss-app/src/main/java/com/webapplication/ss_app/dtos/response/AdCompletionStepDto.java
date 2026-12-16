package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdCompletionStepDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String code;
	private boolean done;
}
