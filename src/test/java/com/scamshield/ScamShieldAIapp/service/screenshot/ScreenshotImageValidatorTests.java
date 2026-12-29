package com.scamshield.ScamShieldAIapp.service.screenshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ScreenshotImageValidatorTests {

	private final ScreenshotImageValidator validator = new ScreenshotImageValidator();

	@Test
	void acceptsPngWithPngSignature() {
		byte[] png = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};

		assertEquals(MediaType.IMAGE_PNG, validator.validate("image/png", png));
	}

	@Test
	void acceptsJpegWithJpegSignature() {
		byte[] jpeg = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};

		assertEquals(MediaType.IMAGE_JPEG, validator.validate("image/jpeg", jpeg));
	}

	@Test
	void rejectsMismatchedMimeTypeAndSignature() {
		assertThrows(IllegalArgumentException.class,
				() -> validator.validate("image/png", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff}));
	}

	@Test
	void rejectsImagesOverFiveMegabytes() {
		assertThrows(IllegalArgumentException.class,
				() -> validator.validate("image/png", new byte[ScreenshotImageValidator.MAX_FILE_BYTES + 1]));
	}
}
