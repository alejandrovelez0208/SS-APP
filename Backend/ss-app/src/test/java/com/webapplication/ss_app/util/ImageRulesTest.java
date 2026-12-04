package com.webapplication.ss_app.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

class ImageRulesTest {

	@Test
	void acceptsJpegPngAndWebp() {
		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[] { 1 })));
		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.png", "image/png", new byte[] { 1 })));
		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.webp", "image/webp", new byte[] { 1 })));
	}

	@Test
	void rejectsOtherTypesAndLargeFiles() {
		assertThrows(BusinessRuleException.class,
				() -> ImageRules.validate(new MockMultipartFile("file", "x.pdf", "application/pdf", new byte[] { 1 })));

		byte[] large = new byte[5 * 1024 * 1024 + 1];
		assertThrows(BusinessRuleException.class,
				() -> ImageRules.validate(new MockMultipartFile("file", "x.jpg", "image/jpeg", large)));
	}
}
