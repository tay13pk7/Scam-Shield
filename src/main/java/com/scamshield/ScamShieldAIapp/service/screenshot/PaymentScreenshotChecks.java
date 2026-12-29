package com.scamshield.ScamShieldAIapp.service.screenshot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import com.scamshield.ScamShieldAIapp.dto.screenshot.PaymentScreenshotExtraction;
import com.scamshield.ScamShieldAIapp.dto.screenshot.ScreenshotCheckResponse;
import com.scamshield.ScamShieldAIapp.dto.screenshot.ScreenshotVerdict;
import org.springframework.stereotype.Component;

@Component
public class PaymentScreenshotChecks {

	private static final Pattern UPI_ID = Pattern.compile("[A-Za-z0-9._-]+@[A-Za-z0-9.-]+");
	private static final String NEXT_STEP =
			"Verify the transaction directly in your bank app. This check cannot confirm a payment is genuine.";

	public Optional<ValidatedPayment> parse(PaymentScreenshotExtraction extraction) {
		if (extraction == null || isUnavailable(extraction.amount()) || isUnavailable(extraction.date())
				|| isUnavailable(extraction.time()) || isUnavailable(extraction.payeeUpiId())
				|| isUnavailable(extraction.utr()) || isUnavailable(extraction.status())) {
			return Optional.empty();
		}

		try {
			String amountText = extraction.amount().replace(",", "").replaceAll("(?i)^₹|^Rs\\.?\\s*", "").trim();
			BigDecimal amount = new BigDecimal(amountText);
			LocalDate date = LocalDate.parse(extraction.date().trim());
			LocalTime time = LocalTime.parse(extraction.time().trim());
			String payeeUpiId = extraction.payeeUpiId().trim();
			if (!UPI_ID.matcher(payeeUpiId).matches()) {
				return Optional.empty();
			}
			String utr = extraction.utr().replaceAll("\\s", "");
			String status = extraction.status().trim().toUpperCase(Locale.ROOT);
			if (!List.of("SUCCESSFUL", "SUCCESS", "COMPLETED", "FAILED", "PENDING").contains(status)) {
				return Optional.empty();
			}
			if (status.equals("SUCCESS") || status.equals("COMPLETED")) {
				status = "SUCCESSFUL";
			}
			return Optional.of(new ValidatedPayment(amount, date, time, payeeUpiId, utr, status));
		}
		catch (NumberFormatException | DateTimeParseException exception) {
			return Optional.empty();
		}
	}

	public ScreenshotCheckResponse evaluate(ValidatedPayment payment, BigDecimal expectedAmount,
			boolean duplicateUtr, LocalDate today) {
		List<String> flags = new ArrayList<>();
		if (payment.date().isAfter(today)) {
			flags.add("Transaction date is in the future");
		}
		if (!payment.utr().matches("\\d{12}")) {
			flags.add("UTR is not 12 digits");
		}
		if (expectedAmount != null && payment.amount().compareTo(expectedAmount) != 0) {
			flags.add("Amount does not match expected amount");
		}
		if (!payment.status().equals("SUCCESSFUL")) {
			flags.add("Transaction status is not successful");
		}
		if (duplicateUtr) {
			flags.add("UTR has already been seen");
		}

		ScreenshotVerdict verdict = flags.isEmpty() ? ScreenshotVerdict.NO_RED_FLAGS : ScreenshotVerdict.SUSPICIOUS;
		return new ScreenshotCheckResponse(verdict, List.copyOf(flags), NEXT_STEP);
	}

	public ScreenshotCheckResponse notSure() {
		return new ScreenshotCheckResponse(ScreenshotVerdict.NOT_SURE,
				List.of("Missing or unreadable transaction fields"), NEXT_STEP);
	}

	private boolean isUnavailable(String value) {
		return value == null || value.isBlank() || value.equalsIgnoreCase("unknown")
				|| value.equalsIgnoreCase("unreadable") || value.equalsIgnoreCase("not visible");
	}

	public record ValidatedPayment(
			BigDecimal amount,
			LocalDate date,
			LocalTime time,
			String payeeUpiId,
			String utr,
			String status) {
	}
}
