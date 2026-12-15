package com.webapplication.ss_app.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
			throw new BusinessRuleException("Didit is not configured");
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
				throw new BusinessRuleException("Could not start the identity verification session");
			}

			DiditSessionResponse body = objectMapper.readValue(response.body(), DiditSessionResponse.class);
			if (body == null || !notBlank(body.getUrl())) {
				throw new BusinessRuleException("Didit returned an empty session");
			}
			return body;

		} catch (BusinessRuleException exception) {
			throw exception;
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new BusinessRuleException("Could not reach the identity verification provider");
		} catch (Exception exception) {
			log.error("Didit session creation failed", exception);
			throw new BusinessRuleException("Could not reach the identity verification provider");
		}
	}

	/**
	 * Consulta el estado actual de la sesión. Devuelve {@code null} si no hay
	 * resultado todavía o si el proveedor no responde.
	 */	public String fetchStatus(String sessionId) {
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
			JsonNode status = node.get("status");
			return status == null || status.isNull() ? null : status.asText();

		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return null;
		} catch (Exception exception) {
			log.warn("Could not fetch the Didit decision: {}", exception.getMessage());
			return null;
		}
	}

	public AgeEstimation estimateAge(MultipartFile selfie) {
		if (!isConfigured()) {
			throw new BusinessRuleException("Didit is not configured");
		}

		try {
			String boundary = "----ssapp" + UUID.randomUUID();
			byte[] body = ageMultipart(boundary, selfie);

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
				throw new BusinessRuleException("Could not estimate age with the provider");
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
			throw new BusinessRuleException("Could not reach the identity verification provider");
		} catch (Exception exception) {
			log.error("Didit age estimation failed", exception);
			throw new BusinessRuleException("Could not estimate age with the provider");
		}
	}

	public record AgeEstimation(Double age, Double score, String status, List<String> warnings) {
	}

	private byte[] ageMultipart(String boundary, MultipartFile selfie) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		writeField(out, boundary, "age_estimation_decline_threshold", "18");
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
