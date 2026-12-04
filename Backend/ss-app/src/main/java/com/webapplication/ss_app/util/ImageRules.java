package com.webapplication.ss_app.util;

import java.util.Set;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

public final class ImageRules {

	private static final long MAX_BYTES = 5L * 1024 * 1024;

	private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

	private ImageRules() {
	}

	public static void validate(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new BusinessRuleException("Image file is required");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new BusinessRuleException("Image must be 5 MB or smaller");
		}
		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
			throw new BusinessRuleException("Only JPEG, PNG and WebP images are allowed");
		}
	}
}
