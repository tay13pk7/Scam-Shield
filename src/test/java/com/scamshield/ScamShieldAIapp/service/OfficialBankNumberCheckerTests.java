package com.scamshield.ScamShieldAIapp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class OfficialBankNumberCheckerTests {

	private final OfficialBankNumberChecker checker =
			new OfficialBankNumberChecker(List.of("18002026161"));

	@Test
	void matchesOfficialNumberRegardlessOfFormatting() {
		assertTrue(checker.isOfficial("1-800-202-6161"));
	}

	@Test
	void identifiesUnlistedNumberWithoutCallingItOfficial() {
		assertFalse(checker.isOfficial("+1 (202) 555-0144"));
	}

	@Test
	void describesPhoneStatusesInMessageOrder() {
		SensitiveDataMasker masker = new SensitiveDataMasker();
		List<String> numbers = masker.findPhoneNumbers(
				"Call 1-800-202-6161 or +1 (202) 555-0144.");

		assertEquals(List.of(
				"Phone 1 is on the official list.",
				"Phone 2 is not on the list."), checker.describe(numbers));
	}
}
