package com.webapplication.ss_app.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Valida la firma de los webhooks de Didit.
 *
 * <p>
 * Acepta las tres variantes documentadas:
 * <ul>
 * <li>{@code X-Signature}: HMAC-SHA256 sobre el cuerpo crudo.</li>
 * <li>{@code X-Signature-V2}: HMAC-SHA256 sobre el JSON canónico (claves
 * ordenadas, separadores compactos, Unicode sin escapar).</li>
 * <li>Las variantes {@code *-Previous} mientras rota el secret.</li>
 * </ul>
 *
 * <p>
 * Rechaza cualquier entrega con más de 5 minutos de antigüedad para evitar
 * replays.
 */
@Slf4j
@Service
public class DiditWebhookVerifier {

	private static final long MAX_SKEW_SECONDS = 300;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${didit.webhook-secret:}")
	private String webhookSecret;

	public boolean isValid(byte[] body, HttpServletRequest request) {
		if (webhookSecret == null || webhookSecret.isBlank()) {
			log.warn("Didit webhook rejected: DIDIT_WEBHOOK_SECRET is not configured");
			return false;
		}

		String timestampHeader = request.getHeader("X-Timestamp");
		if (!isFresh(timestampHeader)) {
			log.warn("Didit webhook rejected: stale or missing X-Timestamp");
			return false;
		}

		if (matchesAny(body, signatureHeaders(request))) {
			return true;
		}

		byte[] canonical = canonicalJson(body);
		if (canonical != null && matchesAny(canonical, signatureV2Headers(request))) {
			return true;
		}

		log.warn("Didit webhook rejected: signature mismatch");
		return false;
	}

	private boolean isFresh(String timestampHeader) {
		if (timestampHeader == null || timestampHeader.isBlank()) {
			return false;
		}
		try {
			long timestamp = Long.parseLong(timestampHeader.trim());
			return Math.abs(Instant.now().getEpochSecond() - timestamp) <= MAX_SKEW_SECONDS;
		} catch (NumberFormatException exception) {
			return false;
		}
	}

	private List<String> signatureHeaders(HttpServletRequest request) {
		return nonBlank(request.getHeader("X-Signature"), request.getHeader("X-Signature-Previous"));
	}

	private List<String> signatureV2Headers(HttpServletRequest request) {
		return nonBlank(request.getHeader("X-Signature-V2"), request.getHeader("X-Signature-V2-Previous"));
	}

	private List<String> nonBlank(String... values) {
		List<String> result = new ArrayList<>();
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				result.add(value.trim());
			}
		}
		return result;
	}

	private boolean matchesAny(byte[] payload, List<String> signatures) {
		for (String signature : signatures) {
			if (matches(payload, signature)) {
				return true;
			}
		}
		return false;
	}

	private boolean matches(byte[] payload, String expectedHex) {
		try {
			byte[] expected = hexToBytes(expectedHex);
			byte[] actual = hmac(payload);

			// Comparación en tiempo constante.
			return java.security.MessageDigest.isEqual(actual, expected);
		} catch (IllegalArgumentException exception) {
			return false;
		}
	}

	private byte[] hmac(byte[] payload) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return mac.doFinal(payload);
		} catch (Exception exception) {
			throw new IllegalStateException("Could not compute the webhook signature", exception);
		}
	}

	private byte[] hexToBytes(String hex) {
		if (hex.length() % 2 != 0) {
			throw new IllegalArgumentException("Invalid hex signature");
		}
		byte[] bytes = new byte[hex.length() / 2];
		for (int i = 0; i < bytes.length; i++) {
			int high = Character.digit(hex.charAt(i * 2), 16);
			int low = Character.digit(hex.charAt(i * 2 + 1), 16);
			if (high < 0 || low < 0) {
				throw new IllegalArgumentException("Invalid hex signature");
			}
			bytes[i] = (byte) ((high << 4) + low);
		}
		return bytes;
	}

	/**
	 * Reconstruye el JSON canónico que usa Didit: claves ordenadas, separadores
	 * compactos y Unicode sin escapar.
	 */
	private byte[] canonicalJson(byte[] body) {
		try {
			JsonNode node = objectMapper.readTree(body);
			return objectMapper.writeValueAsBytes(sort(node));
		} catch (Exception exception) {
			log.warn("Could not canonicalise Didit webhook body: {}", exception.getMessage());
			return null;
		}
	}

	private JsonNode sort(JsonNode node) {
		if (node.isObject()) {
			Map<String, JsonNode> sorted = new TreeMap<>();
			Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
			while (fields.hasNext()) {
				Map.Entry<String, JsonNode> field = fields.next();
				sorted.put(field.getKey(), sort(field.getValue()));
			}

			ObjectNode result = objectMapper.createObjectNode();
			sorted.forEach(result::set);
			return result;
		}

		if (node.isArray()) {
			ArrayNode result = objectMapper.createArrayNode();
			node.forEach(item -> result.add(sort(item)));
			return result;
		}

		return node;
	}
}
