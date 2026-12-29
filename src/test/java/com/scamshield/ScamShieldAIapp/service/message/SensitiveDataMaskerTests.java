package com.scamshield.ScamShieldAIapp.service.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SensitiveDataMaskerTests {

	private final SensitiveDataMasker masker = new SensitiveDataMasker();

	@Test
	void masksPhoneAndAccountNumbers() {
		String masked = masker.mask("Call +1 (202) 555-0144 about account 1234567890123456.");

		assertTrue(masked.contains("[PHONE]"));
		assertTrue(masked.contains("[ACCOUNT]"));
		assertEquals(List.of("+1 (202) 555-0144"),
				masker.findPhoneNumbers("Call +1 (202) 555-0144."));
		assertFalse(masked.contains("202) 555-0144"));
		assertFalse(masked.contains("1234567890123456"));
	}

	@Test
	void treatsReferenceNumbersAsAccountsRatherThanPhones() {
		String message = "UPI Ref: 624819302761";

		assertTrue(masker.findPhoneNumbers(message).isEmpty());
		assertEquals("UPI Ref: [ACCOUNT]", masker.mask(message));
	}

	@Test
	void recognizesIndianMobileAndTollFreeNumbers() {
		String message = "9876500010, 91-98765-43210, 1800-202-6161, 1800 11 2211, 18002026161";

		assertEquals(List.of("9876500010", "91-98765-43210", "1800-202-6161",
				"1800 11 2211", "18002026161"), masker.findPhoneNumbers(message));
		assertEquals("[PHONE], [PHONE], [PHONE], [PHONE], [PHONE]", masker.mask(message));
	}

	@Test
	void masksUpiIdsAndEmailAddresses() {
		String masked = masker.mask("Pay user@okaxis or contact help@example.com.");

		assertTrue(masked.contains("[UPI]"));
		assertTrue(masked.contains("[EMAIL]"));
		assertFalse(masked.contains("user@okaxis"));
		assertFalse(masked.contains("help@example.com"));
	}

	@Test
	void masksPhoneNumberWithinUpiIdAsOneIdentifier() {
		String masked = masker.mask("Send payment to 9876543210@upi.");

		assertTrue(masked.contains("[UPI]"));
		assertFalse(masked.contains("9876543210"));
		assertFalse(masked.contains("@upi"));
	}
}
