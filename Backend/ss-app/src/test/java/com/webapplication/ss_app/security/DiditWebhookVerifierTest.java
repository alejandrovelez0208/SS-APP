package com.webapplication.ss_app.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

class DiditWebhookVerifierTest {

	private static final String SECRET = "test-webhook-secret";

	private DiditWebhookVerifier verifier;

	@BeforeEach
	void setUp() {
		verifier = new DiditWebhookVerifier();
		ReflectionTestUtils.setField(verifier, "webhookSecret", SECRET);
	}

	@Test
	void acceptsAValidRawBodySignature() throws Exception {
		byte[] body = "{\"webhook_type\":\"status.updated\",\"status\":\"Approved\"}"
				.getBytes(StandardCharsets.UTF_8);
		MockHttpServletRequest request = request(body, now(), "X-Signature");

		assertTrue(verifier.isValid(body, request));
	}

	@Test
	void acceptsAValidCanonicalSignature() throws Exception {
		byte[] body = "{\"b\":2,\"a\":1}".getBytes(StandardCharsets.UTF_8);
		byte[] canonical = "{\"a\":1,\"b\":2}".getBytes(StandardCharsets.UTF_8);

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Timestamp", String.valueOf(now()));
		request.addHeader("X-Signature-V2", sign(canonical));

		assertTrue(verifier.isValid(body, request));
	}

	@Test
	void rejectsATamperedBody() throws Exception {
		byte[] original = "{\"status\":\"Approved\"}".getBytes(StandardCharsets.UTF_8);
		byte[] tampered = "{\"status\":\"Declined\"}".getBytes(StandardCharsets.UTF_8);

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Timestamp", String.valueOf(now()));
		request.addHeader("X-Signature", sign(original));

		assertFalse(verifier.isValid(tampered, request));
	}

	@Test
	void rejectsAStaleTimestamp() throws Exception {
		byte[] body = "{}".getBytes(StandardCharsets.UTF_8);

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Timestamp", String.valueOf(now() - 400));
		request.addHeader("X-Signature", sign(body));

		assertFalse(verifier.isValid(body, request));
	}

	@Test
	void rejectsWhenTheSecretIsMissing() throws Exception {
		ReflectionTestUtils.setField(verifier, "webhookSecret", "");
		byte[] body = "{}".getBytes(StandardCharsets.UTF_8);

		assertFalse(verifier.isValid(body, request(body, now(), "X-Signature")));
	}

	@Test
	void acceptsThePreviousSignatureDuringRotation() throws Exception {
		byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
		String oldSignature = signWith(body, "old-secret");
		String currentSignature = sign(body);

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Timestamp", String.valueOf(now()));
		request.addHeader("X-Signature", currentSignature);
		request.addHeader("X-Signature-Previous", oldSignature);

		assertTrue(verifier.isValid(body, request));
	}

	private MockHttpServletRequest request(byte[] body, long timestamp, String header) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Timestamp", String.valueOf(timestamp));
		request.addHeader(header, sign(body));
		return request;
	}

	private long now() {
		return Instant.now().getEpochSecond();
	}

	private String sign(byte[] body) throws Exception {
		return signWith(body, SECRET);
	}

	private String signWith(byte[] body, String secret) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		byte[] digest = mac.doFinal(body);

		StringBuilder hex = new StringBuilder();
		for (byte value : digest) {
			hex.append(String.format("%02x", value));
		}
		return hex.toString();
	}
}
