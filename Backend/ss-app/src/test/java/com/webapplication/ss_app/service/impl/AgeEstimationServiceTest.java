package com.webapplication.ss_app.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.webapplication.ss_app.dtos.response.AgeCheckResultDto;
import com.webapplication.ss_app.repositories.interfaz.ProfileRepository;
import com.webapplication.ss_app.repositories.interfaz.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AgeEstimationServiceTest {

	@Mock
	private DiditClient diditClient;

	@Mock
	private UserRepository userRepository;

	@Mock
	private ProfileRepository profileRepository;

	@Mock
	private FunnelService funnelService;

	@Mock
	private SiteConfigService siteConfigService;

	private AgeEstimationService service;

	@BeforeEach
	void setUp() {
		service = new AgeEstimationService(diditClient, userRepository, profileRepository, funnelService,
				siteConfigService);
		when(siteConfigService.doubleValue(eq("verification_age_pass_min"), anyDouble())).thenReturn(23.0);
		ReflectionTestUtils.setField(service, "passMin", 23.0);
	}

	@Test
	void passesWhenTheEstimatedAgeIsAboveTheThreshold() throws Exception {
		when(diditClient.estimateAge(any(MultipartFile.class), anyDouble()))
				.thenReturn(new DiditClient.AgeEstimation(30.5, 98.0, "Approved", List.of()));

		AgeCheckResultDto result = service.check("ava@test.com", null, selfie());

		assertEquals("PASS", result.getResult());
	}

	@Test
	void escalatesWhenTheEstimatedAgeIsCloseToTheLimit() throws Exception {
		when(diditClient.estimateAge(any(MultipartFile.class), anyDouble()))
				.thenReturn(new DiditClient.AgeEstimation(20.0, 97.0, "Approved", List.of()));

		AgeCheckResultDto result = service.check("ava@test.com", null, selfie());

		assertEquals("ESCALATE", result.getResult());
	}

	@Test
	void escalatesWhenLivenessIsNotApproved() throws Exception {
		when(diditClient.estimateAge(any(MultipartFile.class), anyDouble()))
				.thenReturn(new DiditClient.AgeEstimation(30.0, 5.0, "Declined",
						List.of("LOW_LIVENESS_SCORE")));

		AgeCheckResultDto result = service.check("ava@test.com", null, selfie());

		assertEquals("ESCALATE", result.getResult());
	}

	@Test
	void escalatesWhenNoAgeCouldBeEstimated() throws Exception {
		when(diditClient.estimateAge(any(MultipartFile.class), anyDouble()))
				.thenReturn(new DiditClient.AgeEstimation(null, 90.0, "Declined",
						List.of("AGE_NOT_DETECTED")));

		AgeCheckResultDto result = service.check("ava@test.com", null, selfie());

		assertEquals("ESCALATE", result.getResult());
	}

	private MultipartFile selfie() throws Exception {
		BufferedImage image = new BufferedImage(220, 220, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", output);
		return new MockMultipartFile("file", "selfie.jpg", "image/jpeg", output.toByteArray());
	}
}
