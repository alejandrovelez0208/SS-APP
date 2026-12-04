package com.webapplication.ss_app.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.webapplication.ss_app.exception.BusinessRuleException;
import com.webapplication.ss_app.exception.TooManyAttemptsException;

class LoginAttemptServiceTest {

	private final LoginAttemptService service = new LoginAttemptService();

	@Test
	void blocksAfterFiveFailures() {
		for (int attempt = 0; attempt < 5; attempt++) {
			service.recordFailure("user@test.com");
		}

		assertThrows(TooManyAttemptsException.class, () -> service.assertNotBlocked("user@test.com"));
	}

	@Test
	void clearsFailuresAfterSuccess() {
		service.recordFailure("user@test.com");
		service.recordFailure("user@test.com");
		service.recordSuccess("user@test.com");

		assertDoesNotThrow(() -> service.assertNotBlocked("user@test.com"));
	}

	@Test
	void passwordPolicyRequiresLengthLetterAndNumber() {
		assertThrows(BusinessRuleException.class, () -> PasswordPolicy.validate("short"));
		assertThrows(BusinessRuleException.class, () -> PasswordPolicy.validate("onlyletters"));
		assertDoesNotThrow(() -> PasswordPolicy.validate("secret123"));
	}
}
