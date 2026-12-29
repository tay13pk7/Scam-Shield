package com.scamshield.ScamShieldAIapp.service.message;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OfficialBankNumberChecker {

	private final Set<String> officialNumbers;

	public OfficialBankNumberChecker(
			@Value("${scam-check.official-bank-numbers}") List<String> officialNumbers) {
		this.officialNumbers = officialNumbers.stream()
				.map(OfficialBankNumberChecker::normalize)
				.filter(number -> !number.isEmpty())
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
	}

	public boolean isOfficial(String phoneNumber) {
		return officialNumbers.contains(normalize(phoneNumber));
	}

	public List<String> describe(List<String> phoneNumbers) {
		return IntStream.range(0, phoneNumbers.size())
				.mapToObj(index -> "Phone " + (index + 1) + " is "
						+ (isOfficial(phoneNumbers.get(index)) ? "on the official list." : "not on the list."))
				.toList();
	}

	private static String normalize(String number) {
		return number.replaceAll("\\D", "");
	}
}
