package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class SitemapController {

	private final PublicProfileService publicProfileService;

	@Value("${app.frontend.url:http://localhost:4200}")
	private String frontendUrl;

	@GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
	public ResponseEntity<String> sitemap() {
		String baseUrl = frontendUrl.replaceAll("/+$", "");
		List<Long> ids = publicProfileService.getPublicProfileIds();

		StringBuilder xml = new StringBuilder();
		xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
		xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
		xml.append("<url><loc>").append(baseUrl).append("/profiles</loc></url>");
		for (Long id : ids) {
			xml.append("<url><loc>").append(baseUrl).append("/profiles/").append(id).append("</loc></url>");
		}
		xml.append("</urlset>");

		return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(xml.toString());
	}
}
