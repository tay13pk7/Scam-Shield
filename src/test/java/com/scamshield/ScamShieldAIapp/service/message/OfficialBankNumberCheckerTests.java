package com.scamshield.ScamShieldAIapp.service.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class OfficialBankNumberCheckerTests {

	private final OfficialBankNumberChecker checker =
			new OfficialBankNumberChecker(List.of("18002026161", "1800112211"));

	@Test
	void matchesOfficialNumberRegardlessOfFormatting() {
		assertTrue(checker.isOfficial("1-800-202-6161"));
		assertTrue(checker.isOfficial("1800 11 2211"));
	}

	@Test
	void identifiesUnlistedNumberWithoutCallingItOfficial() {
		assertFalse(checker.isOfficial("+1 (202) 555-0144"));
	}

	@Test
	void describesPhoneStatusesInMessageOrder() {
		SensitiveDataMasker masker = new SensitiveDataMasker();
		List<String> numbers = masker.findPhoneNumbers(
				"Call 1-800-202-6161, +1 (202) 555-0144, or 1800 11 2211.");

		assertEquals(List.of(
				"Phone 1 is on the official list.",
				"Phone 2 is not on the list.",
				"Phone 3 is on the official list."), checker.describe(numbers));
	}
}
