package com.webapplication.ss_app.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

class ImageRulesTest {

	@Test
	void acceptsJpegPngAndWebp() throws IOException {
		byte[] png = imageBytes("png");
		byte[] jpg = imageBytes("jpg");

		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.jpg", "image/jpeg", jpg)));
		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.png", "image/png", png)));
		assertDoesNotThrow(() -> ImageRules.validate(
				new MockMultipartFile("file", "photo.webp", "image/webp", new byte[] { 1 })));
	}

	@Test
	void rejectsOtherTypesLargeFilesAndInvalidImages() {
		assertThrows(BusinessRuleException.class,
				() -> ImageRules.validate(new MockMultipartFile("file", "x.pdf", "application/pdf", new byte[] { 1 })));

		byte[] large = new byte[5 * 1024 * 1024 + 1];
		assertThrows(BusinessRuleException.class,
				() -> ImageRules.validate(new MockMultipartFile("file", "x.jpg", "image/jpeg", large)));

		assertThrows(BusinessRuleException.class,
				() -> ImageRules.validate(new MockMultipartFile("file", "x.png", "image/png", new byte[] { 1 })));
	}

	private byte[] imageBytes(String format) throws IOException {
		BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, format, output);
		return output.toByteArray();
	}
}
