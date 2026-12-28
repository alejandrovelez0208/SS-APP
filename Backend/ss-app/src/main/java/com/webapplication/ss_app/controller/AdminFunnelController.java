package com.webapplication.ss_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.webapplication.ss_app.dtos.response.FunnelOverviewDto;
import com.webapplication.ss_app.service.impl.FunnelService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Admin - Embudo", description = "Conversion del embudo de verificacion")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/funnel")
@RequiredArgsConstructor
public class AdminFunnelController {

	private final FunnelService funnelService;

	@GetMapping
	public ResponseEntity<FunnelOverviewDto> overview(@RequestParam(required = false) Integer days,
			@RequestParam(required = false) String accountType, @RequestParam(required = false) String zone) {
		return ResponseEntity.ok(funnelService.overview(days, accountType, zone));
	}
}
