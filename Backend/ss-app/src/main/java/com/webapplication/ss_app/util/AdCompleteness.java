package com.webapplication.ss_app.util;

import java.util.ArrayList;
import java.util.List;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.ProfilePhoto;

/**
 * Criterio unico de completitud de un anuncio. La barra del panel y la
 * visibilidad publica usan los mismos datos del anuncio, no los campos
 * legados del perfil.
 */
public final class AdCompleteness {

	private AdCompleteness() {
	}

	public record Step(String code, boolean done) {
	}

	public record Result(int percent, List<Step> steps) {
	}

	public static Result evaluate(Ad ad) {
		List<Step> steps = new ArrayList<>();
		if (ad == null) {
			steps.add(new Step("TITLE", false));
			steps.add(new Step("ZONE", false));
			steps.add(new Step("SUMMARY", false));
			steps.add(new Step("DESCRIPTION", false));
			steps.add(new Step("PHOTOS", false));
			steps.add(new Step("PRICE", false));
			steps.add(new Step("SERVICES", false));
			steps.add(new Step("MODALITIES", false));
			steps.add(new Step("SCHEDULE", false));
			return new Result(0, steps);
		}

		boolean title = hasText(ad.getTitle());
		boolean zone = hasText(ad.getCity()) && hasText(ad.getZoneSlug());
		boolean summary = hasText(ad.getSummary());
		boolean description = hasText(ad.getDescription());
		ProfilePhoto cover = ad.getCoverPhoto();
		boolean photos = cover != null && cover.getModerationStatus() == ModerationStatus.APPROVED
				&& ad.getPhotos() != null && !ad.getPhotos().isEmpty();
		boolean price = ad.getPriceFrom() != null && ad.getPriceFrom().signum() > 0;
		boolean services = ad.getServices() != null && !ad.getServices().isEmpty();
		boolean modalities = ad.getModalities() != null && !ad.getModalities().isEmpty();
		boolean schedule = ad.isAvailableAllDay()
				|| (ad.getScheduleFrom() != null && ad.getScheduleTo() != null);

		steps.add(new Step("TITLE", title));
		steps.add(new Step("ZONE", zone));
		steps.add(new Step("SUMMARY", summary));
		steps.add(new Step("DESCRIPTION", description));
		steps.add(new Step("PHOTOS", photos));
		steps.add(new Step("PRICE", price));
		steps.add(new Step("SERVICES", services));
		steps.add(new Step("MODALITIES", modalities));
		steps.add(new Step("SCHEDULE", schedule));

		int percent = 0;
		if (title) {
			percent += 15;
		}
		if (zone) {
			percent += 15;
		}
		if (summary) {
			percent += 10;
		}
		if (description) {
			percent += 10;
		}
		if (photos) {
			percent += 25;
		}
		if (price) {
			percent += 10;
		}
		if (services) {
			percent += 5;
		}
		if (modalities) {
			percent += 5;
		}
		if (schedule) {
			percent += 5;
		}
		return new Result(percent, steps);
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
