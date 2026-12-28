package com.webapplication.ss_app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.webapplication.ss_app.security.JwtAuthenticationFilter;
import com.webapplication.ss_app.security.JsonSecurityHandlers;

import lombok.RequiredArgsConstructor;

/**
 * Reglas de acceso a la API.
 *
 * <p>
 * Criterio general:
 * <ul>
 * <li>Autenticación (login, registro, recuperación): pública, sin sesión.</li>
 * <li>Consultas genéricas de lectura (catálogos, imágenes): públicas.</li>
 * <li>Búsqueda de catálogos del signup: pública (el usuario aún no tiene
 * sesión).</li>
 * <li>Escritura de catálogos e imágenes y listado de usuarios: solo ADMIN.</li>
 * <li>Resto: cualquier usuario autenticado.</li>
 * </ul>
 *
 * <p>
 * El orden de las reglas importa: las más específicas van antes.
 */
@RequiredArgsConstructor
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;

	private final JsonSecurityHandlers jsonSecurityHandlers;

	// ---- Públicos: autenticación sin sesión ----
	private static final String[] PUBLIC_AUTH_ENDPOINTS = { "/api/auth/login", "/api/auth/signup",
			"/api/auth/validate-email*", "/api/auth/verify-email", "/api/auth/resend-verification",
			"/api/auth/forgot-password", "/api/auth/reset-password", "/api/auth/refresh", "/api/auth/logout" };

	// ---- Públicos: consultas genéricas de lectura ----
	private static final String[] PUBLIC_READ_ENDPOINTS = { "/api/catalogs", "/api/catalogs/**", "/api/images/**",
			"/api/public/**", "/sitemap.xml", "/robots.txt", "/api/subscriptions/plans" };

	// ---- Solo ADMIN: escritura en datos compartidos ----
	private static final String[] ADMIN_WRITE_ENDPOINTS = { "/api/catalogs", "/api/catalogs/**",
			"/api/users/**", "/api/admin/**" };

	// ---- Públicos: webhook firmado del proveedor de verificación ----
	private static final String[] PUBLIC_PROVIDER_WEBHOOK_ENDPOINTS = {
			"/api/verification/provider/didit/webhook" };

	// ---- Públicos: documentación OpenAPI (se deshabilita por configuración en producción) ----
	private static final String[] PUBLIC_DOCS_ENDPOINTS = { "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html" };

	// ---- Públicos: reportes y eventos de perfiles ----
	private static final String[] PUBLIC_PROFILE_POST_ENDPOINTS = { "/api/public/profiles/*/report",
			"/api/public/profiles/*/view", "/api/public/profiles/*/showcase/gallery-view",
			"/api/public/listings/*/report", "/api/public/listings/*/view",
			"/api/public/listings/*/gallery-view", "/api/public/ads/*/report",
			"/api/public/ads/*/view", "/api/public/ads/*/gallery-view" };

	// ---- Solo ADMIN: lecturas sensibles ----
	private static final String[] ADMIN_READ_ENDPOINTS = { "/api/users", "/api/users/**", "/api/admin/**" };

	// ---- Moderación: ADMIN y MODERATOR ----
	private static final String[] MODERATION_ENDPOINTS = { "/api/admin/profiles", "/api/admin/profiles/**",
			"/api/admin/photos", "/api/admin/photos/**", "/api/admin/reports", "/api/admin/reports/**",
			"/api/admin/verifications", "/api/admin/verifications/**", "/api/admin/profile-transfers",
			"/api/admin/profile-transfers/**", "/api/admin/audit", "/api/admin/audit/**",
			"/api/admin/videos", "/api/admin/videos/**" };

	// ---- Observabilidad: health público, métricas solo ADMIN ----
	private static final String[] PUBLIC_HEALTH_ENDPOINTS = { "/actuator/health" };

	private static final String[] ADMIN_OBSERVABILITY_ENDPOINTS = { "/actuator/**" };

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http.csrf(csrf -> csrf.disable()).cors(cors -> {
		}).authorizeHttpRequests(auth -> auth.requestMatchers(PUBLIC_AUTH_ENDPOINTS).permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_DOCS_ENDPOINTS).permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_READ_ENDPOINTS).permitAll()
				.requestMatchers(HttpMethod.POST, PUBLIC_PROFILE_POST_ENDPOINTS).permitAll()
				.requestMatchers(HttpMethod.POST, PUBLIC_PROVIDER_WEBHOOK_ENDPOINTS).permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_HEALTH_ENDPOINTS).permitAll()
				.requestMatchers("/error").permitAll()
				.requestMatchers(MODERATION_ENDPOINTS).hasAnyRole("ADMIN", "MODERATOR")
				.requestMatchers(HttpMethod.GET, ADMIN_OBSERVABILITY_ENDPOINTS).hasRole("ADMIN")
				.requestMatchers(HttpMethod.GET, ADMIN_READ_ENDPOINTS).hasRole("ADMIN")
				.requestMatchers(HttpMethod.POST, ADMIN_WRITE_ENDPOINTS).hasRole("ADMIN")
				.requestMatchers(HttpMethod.PATCH, ADMIN_WRITE_ENDPOINTS).hasRole("ADMIN")
				.requestMatchers(HttpMethod.PUT, ADMIN_WRITE_ENDPOINTS).hasRole("ADMIN")
				.requestMatchers(HttpMethod.DELETE, ADMIN_WRITE_ENDPOINTS).hasRole("ADMIN")
				.anyRequest().authenticated())
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(jsonSecurityHandlers)
						.accessDeniedHandler(jsonSecurityHandlers))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}
