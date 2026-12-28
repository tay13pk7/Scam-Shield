package com.scamshield.ScamShieldAIapp.dto;

public record PaymentScreenshotExtraction(
		String amount,
		String date,
		String time,
		String payeeUpiId,
		String utr,
		String status) {
}
