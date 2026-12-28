package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class LegalDocumentsSeedTest {

	@Autowired
	private LegalDocumentService service;

	@Test
	void termsAndPrivacyAreLoadedInSpanishWithVersionAndLey1581() {
		var terms = service.getActive("terms");
		var privacy = service.getActive("privacy");

		assertTrue(terms.getVersion().equals("2026-12-28"));
		assertTrue(privacy.getVersion().equals("2026-12-28"));
		assertFalse(terms.getBody().contains("Terms of Service"));
		assertFalse(privacy.getBody().contains("Privacy Policy"));
		assertTrue(terms.getBody().contains("Estos términos regulan"));
		assertTrue(terms.getTitle().contains("Términos y condiciones"));
		assertTrue(privacy.getBody().contains("Ley 1581 de 2012"));
		assertTrue(privacy.getBody().contains("Superintendencia de Industria y Comercio"));
		assertTrue(privacy.getBody().contains("visitantes"));
		assertTrue(terms.getBody().contains("menores de edad"));
		var how = service.getActive("como-verificamos");
		assertTrue(how.getBody().contains("prueba de vida pasiva"));
		assertTrue(how.getBody().contains("23 años"));
	}
}
