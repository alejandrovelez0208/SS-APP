package com.webapplication.ss_app.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.webapplication.ss_app.exception.TooManyAttemptsException;

/**
 * Bloqueo temporal en memoria tras intentos fallidos de login.
 * Para despliegues con varias instancias se sustituirá por Redis.
 */
@Service
public class LoginAttemptService {

	private static final int MAX_ATTEMPTS = 5;

	private static final long BLOCK_MINUTES = 15;

	private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

	public void assertNotBlocked(String email) {
		Attempt attempt = attempts.get(normalize(email));

		if (attempt != null && attempt.blockedUntil() != null
				&& attempt.blockedUntil().isAfter(java.time.Instant.now())) {
			throw new TooManyAttemptsException("Too many failed attempts. Try again later.");
		}
	}

	public void recordFailure(String email) {
		String key = normalize(email);
		attempts.compute(key, (ignored, current) -> {
			int failures = current == null ? 1 : current.failures() + 1;
			java.time.Instant blockedUntil = failures >= MAX_ATTEMPTS
					? java.time.Instant.now().plusSeconds(BLOCK_MINUTES * 60)
					: null;
			return new Attempt(failures, blockedUntil);
		});
	}

	public void recordSuccess(String email) {
		attempts.remove(normalize(email));
	}

	private String normalize(String email) {
		return email == null ? "" : email.trim().toLowerCase();
	}

	private record Attempt(int failures, java.time.Instant blockedUntil) {
	}
}
