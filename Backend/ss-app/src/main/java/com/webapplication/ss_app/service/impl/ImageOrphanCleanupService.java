package com.webapplication.ss_app.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.webapplication.ss_app.repositories.interfaz.MemberPreferenceRepository;
import com.webapplication.ss_app.repositories.interfaz.ProfilePhotoRepository;

import lombok.RequiredArgsConstructor;

/**
 * Limpia objetos de R2 que ya no están referenciados por la base de datos.
 * Deshabilitado por defecto para evitar borrados accidentales en entornos nuevos.
 */
@Service
@RequiredArgsConstructor
public class ImageOrphanCleanupService {

	private static final Logger logger = LoggerFactory.getLogger(ImageOrphanCleanupService.class);

	private static final String IMAGE_PREFIX = "/api/images/";

	private final R2Service r2Service;

	private final ProfilePhotoRepository profilePhotoRepository;

	private final MemberPreferenceRepository memberPreferenceRepository;

	@Value("${app.images.orphan-cleanup-enabled:false}")
	private boolean enabled;

	@Scheduled(cron = "0 0 4 * * 0")
	public void purgeOrphans() {
		if (!enabled) {
			return;
		}

		Set<String> referenced = new HashSet<>(profilePhotoRepository.findAllStorageKeys());
		for (String avatarUrl : memberPreferenceRepository.findAllAvatarUrls()) {
			if (avatarUrl != null && avatarUrl.startsWith(IMAGE_PREFIX)) {
				referenced.add(avatarUrl.substring(IMAGE_PREFIX.length()));
			}
		}

		List<String> stored = r2Service.listFileKeys();
		int deleted = 0;
		for (String key : stored) {
			if (!referenced.contains(key)) {
				r2Service.deleteFile(key);
				deleted++;
			}
		}
		logger.info("Image orphan cleanup finished: {} deleted", deleted);
	}
}
