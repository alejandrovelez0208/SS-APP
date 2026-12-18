package com.webapplication.ss_app.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.service.impl.SiteConfigService;
import com.webapplication.ss_app.service.impl.WeeklySummaryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public/weekly")
@RequiredArgsConstructor
public class PublicWeeklyController {

	private final WeeklySummaryService weeklySummaryService;

	private final SiteConfigService siteConfigService;

	@GetMapping(value = "/unsubscribe", produces = MediaType.TEXT_HTML_VALUE)
	public ResponseEntity<String> unsubscribe(@RequestParam(required = false) String token) {
		boolean ok = weeklySummaryService.unsubscribe(token);
		String message = ok
				? "Te dimos de baja del resumen semanal. Ya no recibirás estos correos."
				: "El enlace de baja no es válido o ya fue usado.";
		return ResponseEntity.ok("<!doctype html><html lang=\"es\"><head><meta charset=\"utf-8\">"
				+ "<title>Baja del resumen semanal</title></head><body style=\"font-family:sans-serif;padding:32px\">"
				+ "<h1>" + siteConfigService.valueOr("brand_name", "") + "</h1><p>" + message + "</p></body></html>");
	}
}
