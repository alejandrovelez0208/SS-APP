package com.webapplication.ss_app.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.webapplication.ss_app.dtos.enums.ModerationStatus;
import com.webapplication.ss_app.entity.Ad;
import com.webapplication.ss_app.entity.AdPhoto;
import com.webapplication.ss_app.entity.Catalog;
import com.webapplication.ss_app.entity.ProfilePhoto;

class AdCompletenessTest {

	@Test
	void emptyAdIsZeroAndAllStepsAreIncomplete() {
		AdCompleteness.Result result = AdCompleteness.evaluate(new Ad());

		assertEquals(0, result.percent());
		assertEquals(9, result.steps().size());
		assertTrue(result.steps().stream().noneMatch(AdCompleteness.Step::done));
	}

	@Test
	void completeAdIsOneHundredPercent() {
		Ad ad = new Ad();
		ad.setTitle("Aviso publico");
		ad.setCity("Medellin");
		ad.setZoneSlug("el-poblado");
		ad.setSummary("Resumen");
		ad.setDescription("Descripcion larga");
		ad.setPriceFrom(new BigDecimal("250000"));
		ad.setAvailableAllDay(true);
		ProfilePhoto cover = new ProfilePhoto();
		cover.setId(1L);
		cover.setModerationStatus(ModerationStatus.APPROVED);
		ad.setCoverPhoto(cover);
		AdPhoto adPhoto = new AdPhoto();
		adPhoto.setPhoto(cover);
		ad.setPhotos(new ArrayList<>(List.of(adPhoto)));
		Catalog service = new Catalog();
		service.setId(1L);
		ad.setServices(new HashSet<>(List.of(service)));
		Catalog modality = new Catalog();
		modality.setId(2L);
		ad.setModalities(new HashSet<>(List.of(modality)));

		AdCompleteness.Result result = AdCompleteness.evaluate(ad);

		assertEquals(100, result.percent());
		assertTrue(result.steps().stream().allMatch(AdCompleteness.Step::done));
	}

	@Test
	void pendingCoverDoesNotCountAsPhotos() {
		Ad ad = new Ad();
		ad.setTitle("Aviso");
		ProfilePhoto cover = new ProfilePhoto();
		cover.setModerationStatus(ModerationStatus.PENDING);
		ad.setCoverPhoto(cover);

		AdCompleteness.Result result = AdCompleteness.evaluate(ad);

		assertEquals(15, result.percent());
		assertFalse(result.steps().stream().filter(step -> "PHOTOS".equals(step.code())).findFirst().orElseThrow()
				.done());
	}
}
