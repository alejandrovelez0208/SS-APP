package com.webapplication.ss_app.util;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;

/**
 * Validaciones basicas de video: formato MP4, peso y duracion maxima.
 */
public final class VideoRules {

	private VideoRules() {
	}

	public static double validate(MultipartFile file, long maxBytes, double maxDurationSeconds) {
		if (file == null || file.isEmpty()) {
			throw new BusinessRuleException("Video file is required");
		}
		if (file.getSize() > maxBytes) {
			throw new BusinessRuleException("Video is too large");
		}
		String contentType = file.getContentType();
		if (contentType == null || !contentType.toLowerCase().startsWith("video/mp4")) {
			throw new BusinessRuleException("Only MP4 videos are allowed");
		}
		try {
			double duration = mp4DurationSeconds(file.getBytes());
			if (duration <= 0) {
				throw new BusinessRuleException("Could not read the video duration");
			}
			if (duration > maxDurationSeconds) {
				throw new BusinessRuleException("Video must be " + (int) maxDurationSeconds + " seconds or shorter");
			}
			return duration;
		} catch (BusinessRuleException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new BusinessRuleException("Could not read the video");
		}
	}

	private static double mp4DurationSeconds(byte[] data) {
		byte[] tag = "mvhd".getBytes(StandardCharsets.US_ASCII);
		for (int i = 0; i + 32 <= data.length; i++) {
			boolean match = true;
			for (int j = 0; j < tag.length; j++) {
				if (data[i + j] != tag[j]) {
					match = false;
					break;
				}
			}
			if (!match) {
				continue;
			}
			ByteBuffer buffer = ByteBuffer.wrap(data, i + 4, Math.min(28, data.length - (i + 4)));
			int version = buffer.get() & 0xFF;
			buffer.get(new byte[3]);
			if (version == 1) {
				if (buffer.remaining() < 28) {
					return -1;
				}
				buffer.getLong();
				buffer.getLong();
				int timescale = buffer.getInt();
				long duration = buffer.getLong();
				return timescale <= 0 ? -1 : (double) duration / timescale;
			}
			buffer.getInt();
			buffer.getInt();
			if (buffer.remaining() < 8) {
				return -1;
			}
			int timescale = buffer.getInt();
			long duration = buffer.getInt() & 0xFFFFFFFFL;
			return timescale <= 0 ? -1 : (double) duration / timescale;
		}
		return -1;
	}
}
