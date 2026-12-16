package com.webapplication.ss_app.util;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

class VideoRulesTest {

	@Test
	void rejectsNonMp4Video() {
		MockMultipartFile file = new MockMultipartFile("file", "video.webm", "video/webm",
				new byte[] { 1, 2, 3 });
		assertThrows(BusinessRuleException.class, () -> VideoRules.validate(file, 1000, 10));
	}

	@Test
	void rejectsVideoLongerThanTenSeconds() {
		byte[] data = new byte[32];
		System.arraycopy("mvhd".getBytes(StandardCharsets.US_ASCII), 0, data, 0, 4);
		ByteBuffer buffer = ByteBuffer.wrap(data);
		buffer.putInt(16, 1000);
		buffer.putInt(20, 12000);
		MockMultipartFile file = new MockMultipartFile("file", "video.mp4", "video/mp4", data);
		assertThrows(BusinessRuleException.class, () -> VideoRules.validate(file, 100000, 10));
	}

	@Test
	void acceptsAValidTenSecondMp4() {
		byte[] data = new byte[32];
		System.arraycopy("mvhd".getBytes(StandardCharsets.US_ASCII), 0, data, 0, 4);
		ByteBuffer buffer = ByteBuffer.wrap(data);
		buffer.putInt(16, 1000);
		buffer.putInt(20, 10000);
		MockMultipartFile file = new MockMultipartFile("file", "video.mp4", "video/mp4", data);
		assertTrue(VideoRules.validate(file, 100000, 10) <= 10);
	}
}
