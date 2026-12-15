package com.webapplication.ss_app.config;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * Comprueba al arrancar que el almacenamiento configurado esté disponible.
 *
 * <p>
 * Con {@code app.storage.mode=r2} el arranque falla si faltan credenciales o si
 * alguno de los buckets no responde. Con {@code auto} cae a local cuando no hay
 * credenciales reales, para no romper el desarrollo.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class StorageStartupCheck implements ApplicationRunner {

	private final S3Client s3Client;

	@Value("${app.storage.mode:auto}")
	private String mode;

	@Value("${cloudflare.r2.endpoint:}")
	private String endpoint;

	@Value("${cloudflare.r2.access-key:}")
	private String accessKey;

	@Value("${cloudflare.r2.secret-key:}")
	private String secretKey;

	@Value("${cloudflare.r2.bucket-name:}")
	private String bucket;

	@Value("${cloudflare.r2.verification-bucket-name:}")
	private String verificationBucket;

	@Override
	public void run(ApplicationArguments args) {
		String normalized = mode == null ? "auto" : mode.trim().toLowerCase(Locale.ROOT);

		if ("local".equals(normalized)) {
			log.info("Storage mode: local (explicit)");
			return;
		}

		if (!configured()) {
			if ("r2".equals(normalized)) {
				throw new IllegalStateException(
						"app.storage.mode=r2 but R2 credentials are missing or still placeholders");
			}
			log.info("Storage mode: local (R2 not configured)");
			return;
		}

		if ("auto".equals(normalized)) {
			log.info("Storage mode: r2 (credentials detected)");
		}

		checkBucket(bucket);
		checkBucket(verificationBucket);
		log.info("R2 OK: {}, {}", bucket, verificationBucket);
	}

	private void checkBucket(String name) {
		try {
			s3Client.headBucket(HeadBucketRequest.builder().bucket(name).build());
		} catch (S3Exception exception) {
			throw new IllegalStateException("Cannot access R2 bucket '" + name + "' (HTTP "
					+ exception.statusCode() + "). Check the name and the access key permissions.",
					exception);
		}
	}

	private boolean configured() {
		return endpoint != null && !endpoint.isBlank()
				&& !endpoint.contains("example.r2.cloudflarestorage.com")
				&& accessKey != null && !accessKey.isBlank() && !"dev-access-key".equals(accessKey)
				&& secretKey != null && !secretKey.isBlank() && !"dev-secret-key".equals(secretKey);
	}
}
