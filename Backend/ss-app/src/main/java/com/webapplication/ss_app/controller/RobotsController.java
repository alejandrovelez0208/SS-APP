package com.webapplication.ss_app.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RobotsController {

	@Value("${app.public.url:${app.frontend.url:http://localhost:4200}}")
	private String publicUrl;

	@GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
	public ResponseEntity<String> robots() {
		String base = publicUrl.replaceAll("/+$", "");
		String body = """
				User-agent: *
				Allow: /
				Disallow: /admin
				Disallow: /panel
				Disallow: /*?*

				Sitemap: %s/sitemap.xml
				""".formatted(base);
		return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(body);
	}
}
