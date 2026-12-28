package com.webapplication.ss_app.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.service.interfaz.VerificationDocumentStorage;

import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Guarda los documentos de verificaciÃ³n en un bucket privado independiente.
 *
 * <p>
 * Si R2 no estÃ¡ configurado, usa un directorio local privado para que el flujo
 * manual se pueda probar sin credenciales externas.
 */
@Service
@RequiredArgsConstructor
public class R2VerificationStorage implements VerificationDocumentStorage {

	private final S3Client s3Client;

	@Value("${cloudflare.r2.verification-bucket-name:ss-app-verification-private}")
	private String bucketName;

	@Value("${cloudflare.r2.endpoint:}")
	private String endpoint;

	@Value("${cloudflare.r2.access-key:}")
	private String accessKey;

	@Value("${cloudflare.r2.secret-key:}")
	private String secretKey;

	@Value("${app.storage.mode:auto}")
	private String storageMode;

	@Value("${app.storage.local-dir:./data}")
	private String localDir;

	@Override
	public String store(MultipartFile file, String prefix) {
		String key = "verification/" + sanitize(prefix) + "/" + UUID.randomUUID() + extension(file.getContentType());

		if (!usesR2()) {
			try {
				Path path = localRoot().resolve(key).normalize();
				Files.createDirectories(path.getParent());
				Files.write(path, file.getBytes());
				return key;
			} catch (IOException exception) {
				throw new BusinessRuleException("Could not store the verification document");
			}
		}

		try {
			PutObjectRequest request = PutObjectRequest.builder().bucket(bucketName).key(key)
					.contentType(file.getContentType()).build();
			s3Client.putObject(request, RequestBody.fromBytes(file.getBytes()));
			return key;
		} catch (IOException exception) {
			throw new BusinessRuleException("Could not store the verification document");
		}
	}

	@Override
	public byte[] read(String storageKey) {
		if (!usesR2()) {
			try {
				return Files.readAllBytes(localRoot().resolve(storageKey).normalize());
			} catch (IOException exception) {
				throw new BusinessRuleException("Could not read the verification document");
			}
		}

		ResponseBytes<GetObjectResponse> bytes = s3Client
				.getObjectAsBytes(GetObjectRequest.builder().bucket(bucketName).key(storageKey).build());
		return bytes.asByteArray();
	}

	@Override
	public void delete(String storageKey) {
		if (storageKey == null || storageKey.isBlank()) {
			return;
		}

		if (!usesR2()) {
			try {
				Files.deleteIfExists(localRoot().resolve(storageKey).normalize());
			} catch (IOException ignored) {
				// La purga se reintenta en la siguiente ejecuciÃ³n.
			}
			return;
		}

		s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(storageKey).build());
	}

	private boolean usesR2() {
		String mode = storageMode == null ? "auto" : storageMode.trim().toLowerCase(java.util.Locale.ROOT);
		if ("r2".equals(mode)) {
			return true;
		}
		if ("local".equals(mode)) {
			return false;
		}
		return endpoint != null && !endpoint.isBlank()
				&& !endpoint.contains("example.r2.cloudflarestorage.com")
				&& accessKey != null && !accessKey.isBlank() && !"dev-access-key".equals(accessKey)
				&& secretKey != null && !secretKey.isBlank() && !"dev-secret-key".equals(secretKey);
	}

	private Path localRoot() {
		return Paths.get(localDir).toAbsolutePath().normalize();
	}

	private String sanitize(String prefix) {
		return prefix == null ? "unknown" : prefix.replaceAll("[^a-zA-Z0-9_-]", "_");
	}

	private String extension(String contentType) {
		if (contentType == null) {
			return ".bin";
		}
		return switch (contentType.toLowerCase(Locale.ROOT)) {
			case "image/jpeg" -> ".jpg";
			case "image/png" -> ".png";
			case "image/webp" -> ".webp";
			case "application/pdf" -> ".pdf";
			default -> ".bin";
		};
	}
}
