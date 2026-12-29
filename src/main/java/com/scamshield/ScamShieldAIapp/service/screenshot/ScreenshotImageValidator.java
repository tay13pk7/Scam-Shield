package com.scamshield.ScamShieldAIapp.service.screenshot;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

@Component
public class ScreenshotImageValidator {

	public static final int MAX_FILE_BYTES = 5 * 1024 * 1024;
	private static final byte[] PNG_SIGNATURE = {
			(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
	};

	public MediaType validate(String contentType, byte[] image) {
		if (image == null || image.length == 0) {
			throw new IllegalArgumentException("Image file is empty");
		}
		if (image.length > MAX_FILE_BYTES) {
			throw new IllegalArgumentException("Image must not exceed 5 MB");
		}
		if (MediaType.IMAGE_PNG_VALUE.equalsIgnoreCase(contentType) && hasPngSignature(image)) {
			return MediaType.IMAGE_PNG;
		}
		if (MediaType.IMAGE_JPEG_VALUE.equalsIgnoreCase(contentType) && hasJpegSignature(image)) {
			return MediaType.IMAGE_JPEG;
		}
		throw new IllegalArgumentException("Only valid PNG and JPG images are accepted");
	}

	private boolean hasPngSignature(byte[] image) {
		if (image.length < PNG_SIGNATURE.length) {
			return false;
		}
		for (int index = 0; index < PNG_SIGNATURE.length; index++) {
			if (image[index] != PNG_SIGNATURE[index]) {
				return false;
			}
		}
		return true;
	}

	private boolean hasJpegSignature(byte[] image) {
		return image.length >= 3 && image[0] == (byte) 0xff
				&& image[1] == (byte) 0xd8 && image[2] == (byte) 0xff;
	}
}
