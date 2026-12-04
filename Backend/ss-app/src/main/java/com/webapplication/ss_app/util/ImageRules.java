package com.webapplication.ss_app.util;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Set;

import javax.imageio.ImageIO;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

public final class ImageRules {

	private static final long MAX_BYTES = 5L * 1024 * 1024;

	private static final int MIN_DIMENSION = 200;

	private static final int MAX_DIMENSION = 6000;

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

		// ImageIO no decodifica WebP sin plugins; validamos dimensiones en JPEG/PNG.
		if (!"image/webp".equalsIgnoreCase(contentType)) {
			validateDimensions(file);
		}
	}

	private static void validateDimensions(MultipartFile file) {
		try {
			BufferedImage image = ImageIO.read(file.getInputStream());
			if (image == null) {
				throw new BusinessRuleException("The file is not a valid image");
			}
			if (image.getWidth() < MIN_DIMENSION || image.getHeight() < MIN_DIMENSION) {
				throw new BusinessRuleException("Image must be at least 200x200 pixels");
			}
			if (image.getWidth() > MAX_DIMENSION || image.getHeight() > MAX_DIMENSION) {
				throw new BusinessRuleException("Image must be 6000x6000 pixels or smaller");
			}
		} catch (IOException exception) {
			throw new BusinessRuleException("Could not read the image");
		}
	}
}
