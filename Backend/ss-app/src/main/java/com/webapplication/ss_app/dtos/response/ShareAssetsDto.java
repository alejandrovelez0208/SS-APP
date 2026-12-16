package com.webapplication.ss_app.dtos.response;

import java.io.Serializable;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ShareAssetsDto implements Serializable {

	private static final long serialVersionUID = 1L;

	private String url;
	private String path;
	private String embedHtml;
}
