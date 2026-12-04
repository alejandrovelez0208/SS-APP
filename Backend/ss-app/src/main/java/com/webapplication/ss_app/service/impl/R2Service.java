package com.webapplication.ss_app.service.impl;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
@Service
public class R2Service {

	private final S3Client s3Client;

	@Value("${cloudflare.r2.bucket-name}")
	private String bucketName;

	public R2Service(S3Client s3Client) {
		this.s3Client = s3Client;
	}

	public String uploadFile(MultipartFile file) throws IOException {
		String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();

		PutObjectRequest putObjectRequest = PutObjectRequest.builder().bucket(bucketName).key(fileName)
				.contentType(file.getContentType()).build();

		s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));

		return fileName;
	}

	public ResponseBytes<GetObjectResponse> getFile(String fileName) {
		GetObjectRequest getObjectRequest = GetObjectRequest.builder().bucket(bucketName).key(fileName).build();

		return s3Client.getObjectAsBytes(getObjectRequest);
	}

	public void deleteFile(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return;
		}
		s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(fileName).build());
	}

	public List<String> listFileKeys() {
		ListObjectsV2Response response = s3Client
				.listObjectsV2(ListObjectsV2Request.builder().bucket(bucketName).build());
		return response.contents().stream().map(software.amazon.awssdk.services.s3.model.S3Object::key).toList();
	}
}
