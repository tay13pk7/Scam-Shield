package com.scamshield.ScamShieldAIapp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.scamshield.ScamShieldAIapp.service.screenshot.PaymentScreenshotService;
import com.scamshield.ScamShieldAIapp.service.screenshot.ScreenshotImageValidator;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ScreenshotCheckControllerTests {

	@Test
	void reportsWhenVisionModelIsNotConfigured() {
		PaymentScreenshotService service = mock(PaymentScreenshotService.class);
		when(service.isVisionModelConfigured()).thenReturn(false);
		ScreenshotCheckController controller = new ScreenshotCheckController(service,
				mock(ScreenshotImageValidator.class));

		ResponseStatusException exception = assertThrows(ResponseStatusException.class,
				() -> controller.checkScreenshot(null, null));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
		assertEquals("Screenshot checking is not configured: NVIDIA_VISION_MODEL is not set",
				exception.getReason());
	}
}
