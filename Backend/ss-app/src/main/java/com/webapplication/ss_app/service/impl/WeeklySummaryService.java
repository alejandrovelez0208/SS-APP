package com.webapplication.ss_app.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webapplication.ss_app.dtos.response.WeeklyNotificationDto;
import com.webapplication.ss_app.entity.Account;
import com.webapplication.ss_app.entity.Profile;
import com.webapplication.ss_app.entity.User;
import com.webapplication.ss_app.exception.ResourceNotFoundException;
import com.webapplication.ss_app.repositories.interfaz.AccountRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileContactEventRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WeeklySummaryService {

	private final UserRepository userRepository;

	private final AccountRepository accountRepository;

	private final ProfileRepository profileRepository;

	private final ProfileContactEventRepository contactEventRepository;

	private final EmailOutboxService emailOutboxService;

	private final SiteConfigService siteConfigService;

	@Value("${app.public.url:http://localhost:4200}")
	private String publicUrl;

	@Value("${app.whatsapp.api-url:}")
	private String whatsappApiUrl;

	@Value("${app.whatsapp.api-token:}")
	private String whatsappApiToken;

	@Value("${app.whatsapp.weekly-template:}")
	private String whatsappWeeklyTemplate;

	@Transactional
	public WeeklyNotificationDto get(String email) {
		User user = findUser(email);
		Account account = user.getAccount();
		return WeeklyNotificationDto.builder()
				.optIn(account.isWeeklySummaryOptIn())
				.whatsappOptIn(account.isWeeklySummaryWhatsappOptIn())
				.email(user.getEmail())
				.build();
	}

	@Transactional
	public WeeklyNotificationDto set(String email, boolean optIn, Boolean whatsappOptIn) {
		User user = findUser(email);
		Account account = user.getAccount();
		account.setWeeklySummaryOptIn(optIn);
		if (whatsappOptIn != null) {
			account.setWeeklySummaryWhatsappOptIn(whatsappOptIn && optIn);
		} else if (!optIn) {
			account.setWeeklySummaryWhatsappOptIn(false);
		}
		if ((optIn || account.isWeeklySummaryWhatsappOptIn())
				&& (account.getWeeklyUnsubscribeToken() == null
						|| account.getWeeklyUnsubscribeToken().isBlank())) {
			account.setWeeklyUnsubscribeToken(UUID.randomUUID().toString());
		}
		accountRepository.save(account);
		return WeeklyNotificationDto.builder()
				.optIn(account.isWeeklySummaryOptIn())
				.whatsappOptIn(account.isWeeklySummaryWhatsappOptIn())
				.email(user.getEmail())
				.build();
	}

	@Transactional
	public boolean unsubscribe(String token) {
		if (token == null || token.isBlank()) {
			return false;
		}
		return accountRepository.findByWeeklyUnsubscribeToken(token).map(account -> {
			account.setWeeklySummaryOptIn(false);
			accountRepository.save(account);
			return true;
		}).orElse(false);
	}

	@Scheduled(cron = "${app.notifications.weekly-cron:0 0 9 * * MON}")
	@Transactional
	public void sendWeeklySummaries() {
		Instant now = Instant.now();
		Instant from = now.minus(7, ChronoUnit.DAYS);
		for (Account account : accountRepository.findAll()) {
			if (!account.isWeeklySummaryOptIn() || account.getOwner() == null
					|| !account.getOwner().isEnabled()) {
				continue;
			}
			User owner = account.getOwner();
			List<Profile> profiles = profileRepository.findByAccountIdWithPhotos(account.getIdAccount());
			if (profiles.isEmpty()) {
				continue;
			}
			long views = 0;
			long clicks = 0;
			for (Profile profile : profiles) {
				views += contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtBetween(
						profile.getId(), "VIEW", from, now);
				clicks += contactEventRepository.countByProfileIdAndEventTypeAndOccurredAtBetween(
						profile.getId(), "CONTACT_CLICK", from, now);
			}
			String base = publicUrl == null ? "" : publicUrl.replaceAll("/+$", "");
			String unsubscribe = base + "/api/public/weekly/unsubscribe?token="
					+ account.getWeeklyUnsubscribeToken();
			String brand = siteConfigService.valueOr("brand_name", "");
			String body = "Hola,\n\nResumen semanal de tus anuncios en " + brand + ":\n"
					+ "- Vistas: " + views + "\n"
					+ "- Clics de contacto: " + clicks + "\n\n"
					+ "Para dejar de recibir este correo: " + unsubscribe + "\n";
			emailOutboxService.enqueue(owner.getEmail(), brand + " - Resumen semanal", body);

			if (account.isWeeklySummaryWhatsappOptIn()) {
				String phone = profiles.stream()
						.map(profile -> (profile.getPhoneCountryCode() == null ? "" : profile.getPhoneCountryCode())
								+ (profile.getPhoneNumber() == null ? "" : profile.getPhoneNumber()))
						.map(value -> value.replaceAll("[^0-9]", ""))
						.filter(value -> !value.isBlank())
						.findFirst()
						.orElse(null);
				if (phone != null) {
					String message = siteConfigService.valueOr("whatsapp_weekly_template", whatsappWeeklyTemplate)
							.replace("{views}", String.valueOf(views))
							.replace("{clicks}", String.valueOf(clicks))
							.replace("{unsubscribe}", unsubscribe);
					sendWhatsApp(phone, message);
				}
			}
		}
	}

	private void sendWhatsApp(String phone, String message) {
		if (whatsappApiUrl == null || whatsappApiUrl.isBlank()) {
			return;
		}
		try {
			String payload = "{\"to\":\"" + phone + "\",\"message\":\""
					+ message.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
			java.net.http.HttpRequest.Builder builder = java.net.http.HttpRequest
					.newBuilder(java.net.URI.create(whatsappApiUrl))
					.header("Content-Type", "application/json")
					.POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload));
			if (whatsappApiToken != null && !whatsappApiToken.isBlank()) {
				builder.header("Authorization", "Bearer " + whatsappApiToken);
			}
			java.net.http.HttpClient.newHttpClient().send(builder.build(),
					java.net.http.HttpResponse.BodyHandlers.discarding());
		} catch (Exception exception) {
			// Un fallo del proveedor de WhatsApp no debe detener el envio de correos.
		}
	}

	private User findUser(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
	}
}
