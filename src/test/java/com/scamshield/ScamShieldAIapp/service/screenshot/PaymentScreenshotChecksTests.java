package com.scamshield.ScamShieldAIapp.service.screenshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.scamshield.ScamShieldAIapp.dto.screenshot.PaymentScreenshotExtraction;
import com.scamshield.ScamShieldAIapp.dto.screenshot.ScreenshotVerdict;
import org.junit.jupiter.api.Test;

class PaymentScreenshotChecksTests {

	private final PaymentScreenshotChecks checks = new PaymentScreenshotChecks();
	private final LocalDate today = LocalDate.of(2026, 12, 28);

	@Test
	void returnsNoRedFlagsForReadableSuccessfulPayment() {
		var payment = checks.parse(extraction("250.00", "2026-12-27", "SUCCESSFUL", "123456789012"))
				.orElseThrow();

		var result = checks.evaluate(payment, new BigDecimal("250.00"), false, today);

		assertEquals(ScreenshotVerdict.NO_RED_FLAGS, result.verdict());
		assertTrue(result.flags().isEmpty());
		assertTrue(result.nextStep().contains("bank app"));
	}

	@Test
	void flagsFutureTransactionDate() {
		var payment = checks.parse(extraction("250.00", "2026-12-29", "SUCCESSFUL", "123456789012"))
				.orElseThrow();

		var result = checks.evaluate(payment, null, false, today);

		assertTrue(result.flags().contains("Transaction date is in the future"));
	}

	@Test
	void flagsUtrThatIsNotTwelveDigits() {
		var payment = checks.parse(extraction("250.00", "2026-12-27", "SUCCESSFUL", "12345678901"))
				.orElseThrow();

		var result = checks.evaluate(payment, null, false, today);

		assertTrue(result.flags().contains("UTR is not 12 digits"));
	}

	@Test
	void flagsAmountMismatch() {
		var payment = checks.parse(extraction("250.00", "2026-12-27", "SUCCESSFUL", "123456789012"))
				.orElseThrow();

		var result = checks.evaluate(payment, new BigDecimal("200.00"), false, today);

		assertTrue(result.flags().contains("Amount does not match expected amount"));
	}

	@Test
	void flagsNonSuccessfulStatusAndPreviouslySeenUtr() {
		var payment = checks.parse(extraction("250.00", "2026-12-27", "PENDING", "123456789012"))
				.orElseThrow();

		var result = checks.evaluate(payment, null, true, today);

		assertTrue(result.flags().contains("Transaction status is not successful"));
		assertTrue(result.flags().contains("UTR has already been seen"));
		assertEquals(ScreenshotVerdict.SUSPICIOUS, result.verdict());
	}

	@Test
	void returnsNotSureWhenARequiredFieldIsUnreadable() {
		assertTrue(checks.parse(extraction("unknown", "2026-12-27", "SUCCESSFUL", "123456789012"))
				.isEmpty());
		assertEquals(ScreenshotVerdict.NOT_SURE, checks.notSure().verdict());
	}

	private PaymentScreenshotExtraction extraction(String amount, String date, String status, String utr) {
		return new PaymentScreenshotExtraction(amount, date, "12:30:00", "payee@okbank", utr, status);
	}
}
