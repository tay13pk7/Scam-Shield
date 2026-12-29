package com.scamshield.ScamShieldAIapp.controller;

import java.io.IOException;
import java.math.BigDecimal;

import com.scamshield.ScamShieldAIapp.dto.screenshot.ScreenshotCheckResponse;
import com.scamshield.ScamShieldAIapp.service.screenshot.PaymentScreenshotService;
import com.scamshield.ScamShieldAIapp.service.screenshot.ScreenshotImageValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/check-screenshot")
public class ScreenshotCheckController {

	private final PaymentScreenshotService paymentScreenshotService;
	private final ScreenshotImageValidator imageValidator;

	public ScreenshotCheckController(PaymentScreenshotService paymentScreenshotService,
			ScreenshotImageValidator imageValidator) {
		this.paymentScreenshotService = paymentScreenshotService;
		this.imageValidator = imageValidator;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ScreenshotCheckResponse checkScreenshot(
			@RequestPart("image") MultipartFile image,
			@RequestParam(required = false) BigDecimal expectedAmount) throws IOException {
		if (!paymentScreenshotService.isVisionModelConfigured()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Screenshot checking is not configured: NVIDIA_VISION_MODEL is not set");
		}
		if (image.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file is required");
		}
		if (expectedAmount != null && expectedAmount.signum() < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "expectedAmount must not be negative");
		}

		byte[] imageBytes = image.getBytes();
		MediaType mediaType;
		try {
			mediaType = imageValidator.validate(image.getContentType(), imageBytes);
		}
		catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
		}
		return paymentScreenshotService.check(imageBytes, mediaType, expectedAmount);
	}
}
