package com.scamshield.ScamShieldAIapp.dto.screenshot;

public record PaymentScreenshotExtraction(
		String amount,
		String date,
		String time,
		String payeeUpiId,
		String utr,
		String status) {
}
