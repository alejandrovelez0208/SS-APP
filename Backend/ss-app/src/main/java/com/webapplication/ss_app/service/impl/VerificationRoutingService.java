package com.webapplication.ss_app.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Decide a quién se envía una nueva solicitud de verificación.
 *
 * <p>
 * Por defecto todo va a revisión manual. Solo cuando un proveedor automático
 * está habilitado y la cola supera el umbral se marca para el proveedor. La
 * aprobación automática real llega en la fase de integración del proveedor.
 */
@Service
public class VerificationRoutingService {

	@Value("${app.verification.auto-enabled:false}")
	private boolean autoEnabled;

	@Value("${app.verification.queue-threshold:15}")
	private int queueThreshold;

	@Value("${app.verification.provider:didit}")
	private String provider;

	public String resolveProvider(long pendingCount) {
		if (!autoEnabled) {
			return "MANUAL";
		}
		return pendingCount >= queueThreshold ? provider.toUpperCase() : "MANUAL";
	}

	public boolean isAutoEnabled() {
		return autoEnabled;
	}

	public int getQueueThreshold() {
		return queueThreshold;
	}
}
