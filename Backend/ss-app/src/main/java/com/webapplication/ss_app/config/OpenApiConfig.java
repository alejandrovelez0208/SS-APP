package com.webapplication.ss_app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Contrato OpenAPI de la API. Se expone en /v3/api-docs y, en desarrollo,
 * Swagger UI en /swagger-ui.html.
 */
@Configuration
public class OpenApiConfig {

	private static final String BEARER_SCHEME = "bearerAuth";

	@Bean
	OpenAPI ssAppOpenApi() {
		return new OpenAPI()
				.info(new Info().title("SS-App API").version("1.0.0")
						.description("API de autenticación, perfiles, catálogos y administración de SS-App.")
						.contact(new Contact().name("SS-App")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
				.components(new Components().addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
						.name(BEARER_SCHEME).type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
	}
}
