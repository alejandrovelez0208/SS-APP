package com.webapplication.ss_app.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.PublicSitemapEntryDto;
import com.webapplication.ss_app.dtos.response.ZoneDto;
import com.webapplication.ss_app.service.interfaz.PublicProfileService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class SitemapController {

	private final PublicProfileService publicProfileService;

	private final com.webapplication.ss_app.service.impl.PublicAdService publicAdService;

	@Value("${app.public.url:${app.frontend.url:http://localhost:4200}}")
	private String publicUrl;

	@GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
	public ResponseEntity<String> sitemap() {
		String baseUrl = publicUrl.replaceAll("/+$", "");

		StringBuilder xml = new StringBuilder();
		xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
		xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");

		appendUrl(xml, baseUrl + "/profiles", null);

		List<ZoneDto> zones = publicProfileService.getActiveZones();
		for (ZoneDto zone : zones) {
			if (zone.isIndexable()) {
				appendUrl(xml, baseUrl + "/" + zone.getCitySlug() + "/" + zone.getSlug(), null);
			}
		}

		for (PublicSitemapEntryDto entry : publicAdService.getSitemapEntries()) {
			String url;
			if (entry.getSlug() != null && entry.getZoneSlug() != null && entry.getCitySlug() != null) {
				url = baseUrl + "/" + entry.getCitySlug() + "/" + entry.getZoneSlug() + "/" + entry.getSlug();
			} else {
				url = baseUrl + "/profiles/" + entry.getId();
			}
			appendUrl(xml, url, entry.getUpdatedAt() == null ? null : entry.getUpdatedAt().toString());
		}

		xml.append("</urlset>");

		return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(xml.toString());
	}

	private void appendUrl(StringBuilder xml, String url, String lastmod) {
		xml.append("<url><loc>").append(url).append("</loc>");
		if (lastmod != null) {
			xml.append("<lastmod>").append(lastmod).append("</lastmod>");
		}
		xml.append("</url>");
	}
}
