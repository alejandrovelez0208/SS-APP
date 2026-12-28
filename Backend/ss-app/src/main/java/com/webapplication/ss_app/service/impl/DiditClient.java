package com.webapplication.ss_app.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webapplication.ss_app.dtos.response.DiditSessionResponse;
import com.webapplication.ss_app.exception.BusinessRuleException;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

/**
 * Cliente mínimo de la API v3 de Didit para crear sesiones de verificación
 * hosteadas.
 *
 * <p>
 * Usa el cliente HTTP del JDK y serializa con Jackson de forma explícita, para
 * no depender de los conversores por defecto de RestTemplate.
 */
@Slf4j
@Service
public class DiditClient {

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
			.build();

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${didit.api-key:}")
	private String apiKey;

	@Value("${didit.workflow-id:}")
	private String workflowId;

	@Value("${didit.base-url:https://verification.didit.me}")
	private String baseUrl;

	@Value("${app.verification.age.pass-min:23}")
	private double agePassMin;

	@PostConstruct
	void logConfiguration() {
		log.info("Didit configuration: configured={}, workflowLength={}, baseUrl={}", isConfigured(),
				workflowId == null ? 0 : workflowId.trim().length(), normalizedBaseUrl());
	}

	public boolean isConfigured() {
		return notBlank(apiKey) && notBlank(workflowId) && notBlank(baseUrl);
	}

	public DiditSessionResponse createSession(String vendorData, String callbackUrl) {
		if (!isConfigured()) {
			throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
		}

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("workflow_id", workflowId.trim());
		payload.put("vendor_data", vendorData);
		if (notBlank(callbackUrl)) {
			payload.put("callback", callbackUrl.trim());
		}

		try {
			String json = objectMapper.writeValueAsString(payload);

			HttpRequest request = HttpRequest.newBuilder(URI.create(normalizedBaseUrl() + "/v3/session/"))
					.timeout(Duration.ofSeconds(25))
					.header("x-api-key", apiKey.trim())
					.header("Content-Type", "application/json")
					.header("Accept", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
					.build();

			HttpResponse<String> response = httpClient.send(request,
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

			if (response.statusCode() / 100 != 2) {
				log.warn("Didit session creation failed with status {}: {}", response.statusCode(),
						response.body());
				throw new BusinessRuleException(
						"La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
			}

			DiditSessionResponse body = objectMapper.readValue(response.body(), DiditSessionResponse.class);
			if (body == null || !notBlank(body.getUrl())) {
				throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
			}
			return body;

		} catch (BusinessRuleException exception) {
			throw exception;
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
		} catch (Exception exception) {
			log.error("Didit session creation failed", exception);
			throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
		}
	}

	/**
	 * Consulta el estado actual de la sesión. Devuelve {@code null} si no hay
	 * resultado todavía o si el proveedor no responde.
	 */	public Decision fetchDecision(String sessionId) {
		if (!isConfigured() || !notBlank(sessionId)) {
			return null;
		}

		try {
			HttpRequest request = HttpRequest
					.newBuilder(URI.create(
							normalizedBaseUrl() + "/v3/session/" + sessionId.trim() + "/decision/"))
					.timeout(Duration.ofSeconds(20))
					.header("x-api-key", apiKey.trim())
					.header("Accept", "application/json")
					.GET()
					.build();

			HttpResponse<String> response = httpClient.send(request,
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

			if (response.statusCode() == 404) {
				return null;
			}
			if (response.statusCode() / 100 != 2) {
				log.warn("Didit decision lookup failed with status {}: {}", response.statusCode(),
						response.body());
				return null;
			}

			JsonNode node = objectMapper.readTree(response.body());
			Decision decision = parseDecision(node);
			return decision.status() == null ? null : decision;

		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return null;
		} catch (Exception exception) {
			log.warn("Could not fetch the Didit decision: {}", exception.getMessage());
			return null;
		}
	}

	Decision parseDecision(JsonNode root) {
		JsonNode decisionNode = root.path("decision").isObject() ? root.path("decision") : root;
		JsonNode checks = firstObject(root.path("checks"), decisionNode.path("checks"), decisionNode, root);
		String status = firstText(root, "status");
		if (status == null) {
			status = firstText(decisionNode, "status");
		}
		boolean idDocument = checkPassed(checks, root, decisionNode,
				"id_verification", "id_verification_status", "id_document", "document_verification");
		boolean liveness = checkPassed(checks, root, decisionNode,
				"liveness", "passive_liveness", "liveness_check", "liveness_status");
		boolean faceMatch = checkPassed(checks, root, decisionNode,
				"face_match", "face_match_1_1", "face_matching", "face_match_status");
		Integer documentAge = documentAge(root, decisionNode, checks);
		return new Decision(status, idDocument, liveness, faceMatch, documentAge);
	}

	private JsonNode firstObject(JsonNode... nodes) {
		for (JsonNode node : nodes) {
			if (node != null && node.isObject()) {
				return node;
			}
		}
		return null;
	}

	private boolean checkPassed(JsonNode checks, JsonNode root, JsonNode decision, String... keys) {
		for (String key : keys) {
			JsonNode node = field(checks, key);
			if (node == null) {
				node = field(root, key);
			}
			if (node == null) {
				node = field(decision, key);
			}
			if (node == null) {
				continue;
			}
			if (node.isBoolean()) {
				return node.asBoolean();
			}
			if (node.isTextual()) {
				if (approvedText(node.asText())) {
					return true;
				}
				continue;
			}
			if (node.isObject()) {
				Boolean objectResult = objectPassed(node);
				if (objectResult != null) {
					return objectResult;
				}
			}
		}
		return false;
	}

	private JsonNode field(JsonNode node, String key) {
		if (node == null || !node.isObject()) {
			return null;
		}
		JsonNode value = node.get(key);
		if (value != null) {
			return value;
		}
		return node.get(key + "_status");
	}

	private Boolean objectPassed(JsonNode node) {
		for (String field : new String[] { "status", "result", "verdict", "approved", "passed", "verified", "success" }) {
			JsonNode value = node.get(field);
			if (value == null || value.isNull()) {
				continue;
			}
			if (value.isBoolean()) {
				return value.asBoolean();
			}
			if (value.isTextual()) {
				return approvedText(value.asText());
			}
		}
		return null;
	}

	private boolean approvedText(String value) {
		String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
		return normalized.equals("approved") || normalized.equals("passed") || normalized.equals("verified")
				|| normalized.equals("success") || normalized.equals("valid") || normalized.equals("clear")
				|| normalized.equals("true") || normalized.equals("confirmed");
	}

	private String firstText(JsonNode node, String field) {
		if (node == null || !node.isObject()) {
			return null;
		}
		JsonNode value = node.get(field);
		return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText();
	}

	private Integer documentAge(JsonNode root, JsonNode decision, JsonNode checks) {
		Integer numericAge = numericAge(root, decision, checks);
		if (numericAge != null) {
			return numericAge;
		}
		for (JsonNode container : new JsonNode[] { root, decision, checks }) {
			if (container == null || !container.isObject()) {
				continue;
			}
			for (String nested : new String[] { "id_verification", "id_document", "document_verification" }) {
				JsonNode nestedNode = container.get(nested);
				if (nestedNode == null || !nestedNode.isObject()) {
					continue;
				}
				for (String field : new String[] { "date_of_birth", "dateOfBirth", "birth_date", "dob" }) {
					String raw = firstText(nestedNode, field);
					if (raw == null) {
						continue;
					}
					try {
						LocalDate birth = LocalDate.parse(raw.trim().substring(0, Math.min(10, raw.trim().length())));
						return Period.between(birth, LocalDate.now()).getYears();
					} catch (DateTimeParseException ignored) {
						// intentar siguiente formato
					}
				}
			}
			for (String field : new String[] { "date_of_birth", "dateOfBirth", "birth_date", "dob" }) {
				String raw = firstText(container, field);
				if (raw == null) {
					continue;
				}
				try {
					LocalDate birth = LocalDate.parse(raw.trim().substring(0, Math.min(10, raw.trim().length())));
					return Period.between(birth, LocalDate.now()).getYears();
				} catch (DateTimeParseException ignored) {
					// intentar siguiente formato
				}
			}
		}
		return null;
	}

	private Integer numericAge(JsonNode root, JsonNode decision, JsonNode checks) {
		for (JsonNode container : new JsonNode[] { root, decision, checks }) {
			if (container == null || !container.isObject()) {
				continue;
			}
			for (String field : new String[] { "age", "document_age", "estimated_age" }) {
				JsonNode value = container.get(field);
				if (value == null || value.isNull()) {
					continue;
				}
				if (value.isNumber()) {
					return (int) Math.floor(value.asDouble());
				}
				if (value.isTextual()) {
					try {
						return (int) Math.floor(Double.parseDouble(value.asText().trim()));
					} catch (NumberFormatException ignored) {
						// seguir
					}
				}
			}
		}
		return null;
	}

	public record Decision(String status, boolean idDocumentVerified, boolean passiveLivenessVerified,
			boolean faceMatchVerified, Integer documentAge) {

		public boolean approved() {
			return "approved".equalsIgnoreCase(status == null ? "" : status.trim());
		}

		public boolean hasFullIdentityChecks() {
			return idDocumentVerified && passiveLivenessVerified && faceMatchVerified;
		}
	}

	public AgeEstimation estimateAge(MultipartFile selfie) {
		return estimateAge(selfie, agePassMin);
	}

	public AgeEstimation estimateAge(MultipartFile selfie, double ageThreshold) {
		if (!isConfigured()) {
			throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
		}

		try {
			String boundary = "----ssapp" + UUID.randomUUID();
			byte[] body = ageMultipart(boundary, selfie, ageThreshold);

			HttpRequest request = HttpRequest
					.newBuilder(URI.create(normalizedBaseUrl() + "/v3/age-estimation/"))
					.timeout(Duration.ofSeconds(30))
					.header("x-api-key", apiKey.trim())
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body))
					.build();

			HttpResponse<String> response = httpClient.send(request,
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

			if (response.statusCode() / 100 != 2) {
				log.warn("Didit age estimation failed with status {}: {}", response.statusCode(),
						response.body());
				throw new BusinessRuleException("La verificación de edad no está disponible en este momento. Escríbenos por WhatsApp.");
			}

			JsonNode root = objectMapper.readTree(response.body());
			JsonNode estimation = root.path("age_estimation");

			Double age = estimation.hasNonNull("age_estimation") ? estimation.get("age_estimation").asDouble()
					: null;
			Double score = estimation.hasNonNull("score") ? estimation.get("score").asDouble() : null;
			String status = estimation.hasNonNull("status") ? estimation.get("status").asText() : null;

			List<String> warnings = new ArrayList<>();
			estimation.path("warnings").forEach(warning -> warnings.add(warning.path("risk").asText()));

			return new AgeEstimation(age, score, status, warnings);

		} catch (BusinessRuleException exception) {
			throw exception;
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new BusinessRuleException("La verificación no está disponible en este momento. Escríbenos por WhatsApp.");
		} catch (Exception exception) {
			log.error("Didit age estimation failed", exception);
			throw new BusinessRuleException("La verificación de edad no está disponible en este momento. Escríbenos por WhatsApp.");
		}
	}

	public record AgeEstimation(Double age, Double score, String status, List<String> warnings) {
	}

	private byte[] ageMultipart(String boundary, MultipartFile selfie, double ageThreshold) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		writeField(out, boundary, "age_estimation_decline_threshold",
				String.valueOf((int) Math.round(ageThreshold)));
		writeField(out, boundary, "face_liveness_score_decline_threshold", "30");
		writeField(out, boundary, "save_api_request", "false");

		String filename = selfie.getOriginalFilename() == null ? "selfie.jpg"
				: selfie.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_");
		String contentType = selfie.getContentType() == null ? "image/jpeg" : selfie.getContentType();

		out.write(("--" + boundary + "\r\n"
				+ "Content-Disposition: form-data; name=\"user_image\"; filename=\"" + filename + "\"\r\n"
				+ "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(selfie.getBytes());
		out.write("\r\n".getBytes(StandardCharsets.UTF_8));
		out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

		return out.toByteArray();
	}

	private void writeField(ByteArrayOutputStream out, String boundary, String name, String value)
			throws IOException {
		out.write(("--" + boundary + "\r\n"
				+ "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
				+ value + "\r\n").getBytes(StandardCharsets.UTF_8));
	}

	private String normalizedBaseUrl() {
		String value = baseUrl == null ? "" : baseUrl.trim();
		while (value.endsWith("/")) {
			value = value.substring(0, value.length() - 1);
		}
		return value;
	}

	private boolean notBlank(String value) {
		return value != null && !value.isBlank();
	}
}
