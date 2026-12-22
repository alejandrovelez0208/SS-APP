package com.webapplication.ss_app.config;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * HU-02: marca como deprecadas las rutas antiguas de anuncios mientras se
 * mantienen como alias de compatibilidad.
 */
@Component
public class LegacyDeprecationFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String path = request.getRequestURI();
		if (path != null && (path.startsWith("/api/panel/ads") || path.startsWith("/api/public/ads"))) {
			response.setHeader("Deprecation", "true");
		}
		filterChain.doFilter(request, response);
	}
}
