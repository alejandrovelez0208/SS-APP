package com.webapplication.ss_app.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Publico - Datos de referencia", description = "Nacionalidades y codigos telefonicos")
@RestController
@RequestMapping("/api/public/reference")
public class PublicReferenceDataController {

	@GetMapping("/nationalities")
	public ResponseEntity<String> nationalities() throws IOException {
		return json("reference/nationalities.json");
	}

	@GetMapping("/phone-codes")
	public ResponseEntity<String> phoneCodes() throws IOException {
		return json("reference/phone-codes.json");
	}

	private ResponseEntity<String> json(String path) throws IOException {
		try (InputStream input = new ClassPathResource(path).getInputStream()) {
			return ResponseEntity.ok()
					.contentType(MediaType.APPLICATION_JSON)
					.body(StreamUtils.copyToString(input, StandardCharsets.UTF_8));
		}
	}
}
