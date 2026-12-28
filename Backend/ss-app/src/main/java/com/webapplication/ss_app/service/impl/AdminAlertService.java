package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.DiditBalanceDto;
import com.webapplication.ss_app.dtos.response.ProfileReportDto;
import com.webapplication.ss_app.entity.PaymentOrder;
import com.webapplication.ss_app.repositories.interfaz.PaymentOrderRepository;
import com.webapplication.ss_app.service.interfaz.ModerationAuditService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAlertService {

	private final SiteConfigService siteConfigService;
	private final EmailOutboxService emailOutboxService;
	private final ModerationAuditService moderationAuditService;
	private final PaymentOrderRepository paymentOrderRepository;
	private final AdminOpsService adminOpsService;

	@Value("${app.whatsapp.api-url:}")
	private String whatsappApiUrl;

	@Value("${app.whatsapp.api-token:}")
	private String whatsappApiToken;

	@Transactional
	public void alertUrgentReport(ProfileReportDto report) {
		sendAlert("Reporte urgente de menor de edad",
				"Reporte urgente #" + report.getId() + " sobre el perfil " + report.getProfileName()
						+ ". Motivo: " + report.getReason() + ". Revisa la cola de reportes.");
	}

	@Transactional
	public void alertLowDiditBalance(DiditBalanceDto status) {
		sendAlert("Saldo Didit bajo o por vencer",
				"Saldo de verificaciones Didit: " + status.getBalanceChecks() + " (umbral "
						+ status.getLowBalanceThreshold() + "). Vencimiento: " + status.getCreditExpiresAt()
						+ ". Recarga el saldo para no interrumpir verificaciones.");
	}

	@Scheduled(fixedDelayString = "${app.admin.pending-orders-alert-ms:3600000}")
	public void alertOldPendingOrders() {
		int hours = siteConfigService.intValue("admin_alert_pending_order_hours", 4);
		Instant before = Instant.now().minus(hours, ChronoUnit.HOURS);
		String lastAlerted = siteConfigService.valueOr("admin_alert_last_order_id", "");
		List<PaymentOrder> pending = paymentOrderRepository.findByStatusOrderByCreatedAtAsc("PENDING");
		for (PaymentOrder order : pending) {
			if (order.getCreatedAt() != null && order.getCreatedAt().isBefore(before)
					&& !String.valueOf(order.getId()).equals(lastAlerted)) {
				sendAlert("Pedido pendiente hace más de " + hours + " horas",
						"El pedido #" + order.getId() + " de la cuenta " + order.getAccountId()
								+ " sigue pendiente de revisión.");
				siteConfigService.updateSettings(Map.of("admin_alert_last_order_id", String.valueOf(order.getId())));
				break;
			}
		}
	}

	@Scheduled(cron = "${app.admin.digest-cron:0 0 8,20 * * *}")
	public void sendDigest() {
		String email = siteConfigService.valueOr("admin_alert_email", "");
		if (email == null || email.isBlank()) {
			return;
		}
		Map<String, Long> queues = adminOpsService.queueCounts();
		String body = "Resumen operativo " + Instant.now() + "\n"
				+ "Pedidos pendientes: " + queues.getOrDefault("pendingOrders", 0L) + "\n"
				+ "Reportes pendientes: " + queues.getOrDefault("pendingReports", 0L)
				+ " (urgentes: " + queues.getOrDefault("urgentReports", 0L) + ")\n"
				+ "Fotos pendientes: " + queues.getOrDefault("pendingPhotos", 0L) + "\n"
				+ "Videos pendientes: " + queues.getOrDefault("pendingVideos", 0L) + "\n"
				+ "Verificaciones pendientes: " + queues.getOrDefault("pendingVerifications", 0L) + "\n"
				+ "Anuncios en revisión: " + queues.getOrDefault("pendingListings", 0L);
		sendAlert("Resumen operativo", body);
	}

	private void sendAlert(String subject, String body) {
		String email = siteConfigService.valueOr("admin_alert_email", "");
		boolean sent = false;
		try {
			if (email != null && !email.isBlank()) {
				emailOutboxService.enqueue(email.trim(), "[SweetScort] " + subject, body);
				sent = true;
			}
			String whatsapp = siteConfigService.valueOr("admin_alert_whatsapp", "");
			if ((whatsapp == null || whatsapp.isBlank())) {
				whatsapp = siteConfigService.valueOr("support_whatsapp", "");
			}
			if (whatsapp != null && !whatsapp.isBlank() && whatsappApiUrl != null && !whatsappApiUrl.isBlank()) {
				String payload = "{\"to\":\"" + whatsapp.replaceAll("[^0-9]", "") + "\",\"message\":\""
						+ body.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"}";
				var builder = java.net.http.HttpRequest.newBuilder(java.net.URI.create(whatsappApiUrl))
						.header("Content-Type", "application/json")
						.POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload));
				if (whatsappApiToken != null && !whatsappApiToken.isBlank()) {
					builder.header("Authorization", "Bearer " + whatsappApiToken);
				}
				java.net.http.HttpClient.newHttpClient().send(builder.build(),
						java.net.http.HttpResponse.BodyHandlers.discarding());
				sent = true;
			}
			moderationAuditService.record("system", sent ? "ADMIN_ALERT_SENT" : "ADMIN_ALERT_SKIPPED", "ALERT",
					subject, sent ? "sent" : "no channel configured");
		} catch (Exception exception) {
			log.warn("Could not send admin alert: {}", exception.getMessage());
			moderationAuditService.record("system", "ADMIN_ALERT_FAILED", "ALERT", subject, exception.getMessage());
		}
	}
}
