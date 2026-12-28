package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class DiditClientDecisionTest {

	private final DiditClient client = new DiditClient();
	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void parsesFullIdentityDecisionAndDocumentAge() throws Exception {
		var root = mapper.readTree("""
				{
				  "status": "Approved",
				  "id_verification": {"status": "Approved", "date_of_birth": "1990-01-01"},
				  "liveness": {"status": "Approved"},
				  "face_match": {"status": "Approved", "score": 98}
				}
				""");

		var decision = client.parseDecision(root);

		assertTrue(decision.approved());
		assertTrue(decision.hasFullIdentityChecks());
		assertTrue(decision.documentAge() != null && decision.documentAge() >= 18);
	}

	@Test
	void missingOrFailedChecksDoNotPass() throws Exception {
		var root = mapper.readTree("""
				{
				  "status": "Approved",
				  "id_verification": {"status": "Approved"},
				  "liveness": {"status": "Declined"},
				  "face_match": {"status": "Approved"}
				}
				""");

		var decision = client.parseDecision(root);

		assertFalse(decision.hasFullIdentityChecks());
		assertEquals("Approved", decision.status());
		assertEquals(null, decision.documentAge());
	}
}
