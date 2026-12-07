package com.webapplication.ss_app.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Almacenamiento de imágenes públicas.
 *
 * <p>
 * Si Cloudflare R2 no está configurado (endpoint de ejemplo o credenciales de
 * desarrollo), guarda en disco local para que el proyecto funcione sin cuentas
 * externas. En producción se usa R2 automáticamente al definir las variables.
 */
@Service
public class R2Service {

	private final S3Client s3Client;

	@Value("${cloudflare.r2.bucket-name}")
	private String bucketName;

	@Value("${cloudflare.r2.endpoint:}")
	private String endpoint;

	@Value("${cloudflare.r2.access-key:}")
	private String accessKey;

	@Value("${app.storage.local-dir:./data}")
	private String localDir;

	public R2Service(S3Client s3Client) {
		this.s3Client = s3Client;
	}

	public String uploadFile(MultipartFile file) throws IOException {
		String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
		String safeName = Paths.get(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
		String fileName = UUID.randomUUID() + "_" + safeName;

		if (isLocalMode()) {
			Path directory = localImagesDirectory();
			Files.createDirectories(directory);
			Files.write(directory.resolve(fileName), file.getBytes());
			return fileName;
		}

		PutObjectRequest putObjectRequest = PutObjectRequest.builder().bucket(bucketName).key(fileName)
				.contentType(file.getContentType()).build();

		s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));

		return fileName;
	}

	public ResponseBytes<GetObjectResponse> getFile(String fileName) {
		if (isLocalMode()) {
			try {
				Path path = localImagesDirectory().resolve(safeKey(fileName));
				byte[] data = Files.readAllBytes(path);
				GetObjectResponse response = GetObjectResponse.builder().contentType(contentType(path)).build();
				return ResponseBytes.fromByteArray(response, data);
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}

		GetObjectRequest getObjectRequest = GetObjectRequest.builder().bucket(bucketName).key(fileName).build();

		return s3Client.getObjectAsBytes(getObjectRequest);
	}

	public void deleteFile(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return;
		}

		if (isLocalMode()) {
			try {
				Files.deleteIfExists(localImagesDirectory().resolve(safeKey(fileName)));
			} catch (IOException ignored) {
				// Un fallo local no debe bloquear al usuario.
			}
			return;
		}

		s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(fileName).build());
	}

	public List<String> listFileKeys() {
		if (isLocalMode()) {
			Path directory = localImagesDirectory();
			if (!Files.isDirectory(directory)) {
				return List.of();
			}
			try (var files = Files.list(directory)) {
				return files.map(path -> path.getFileName().toString()).toList();
			} catch (IOException exception) {
				return List.of();
			}
		}

		ListObjectsV2Response response = s3Client
				.listObjectsV2(ListObjectsV2Request.builder().bucket(bucketName).build());
		return response.contents().stream().map(software.amazon.awssdk.services.s3.model.S3Object::key).toList();
	}

	/**
	 * Detecta si estamos en desarrollo sin R2 real configurado.
	 */
	public boolean isLocalMode() {
		return endpoint == null || endpoint.isBlank()
				|| endpoint.contains("example.r2.cloudflarestorage.com")
				|| "dev-access-key".equals(accessKey);
	}

	private Path localImagesDirectory() {
		return Paths.get(localDir, "images").toAbsolutePath().normalize();
	}

	private String safeKey(String fileName) {
		return Paths.get(fileName).getFileName().toString();
	}

	private String contentType(Path path) {
		try {
			String detected = Files.probeContentType(path);
			return detected == null ? "application/octet-stream" : detected;
		} catch (IOException exception) {
			return "application/octet-stream";
		}
	}
}
