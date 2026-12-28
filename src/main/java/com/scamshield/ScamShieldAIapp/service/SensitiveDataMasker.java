package com.scamshield.ScamShieldAIapp.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class SensitiveDataMasker {

	private static final Pattern EMAIL = Pattern.compile(
			"(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b");
	private static final Pattern UPI_ID = Pattern.compile(
			"(?i)(?<![\\w.+-])[\\w.-]+@[A-Z][A-Z0-9.-]*(?![\\w.-])");
	private static final Pattern PHONE = Pattern.compile(
			"(?<!\\w)\\+?\\d[\\d\\s().-]{6,}\\d(?!\\w)");
	private static final Pattern ACCOUNT_NUMBER = Pattern.compile(
			"(?<!\\w)\\d[\\d -]{6,}\\d(?!\\w)");

	public List<String> findPhoneNumbers(String message) {
		String searchable = EMAIL.matcher(message).replaceAll(" ");
		searchable = UPI_ID.matcher(searchable).replaceAll(" ");
		Matcher matcher = PHONE.matcher(searchable);
		List<String> phoneNumbers = new ArrayList<>();
		while (matcher.find()) {
			String phoneNumber = matcher.group();
			int digitCount = phoneNumber.replaceAll("\\D", "").length();
			if (digitCount >= 10 && digitCount <= 15) {
				phoneNumbers.add(phoneNumber);
			}
		}
		return phoneNumbers;
	}

	public String mask(String message) {
		String masked = EMAIL.matcher(message).replaceAll("[EMAIL]");
		masked = UPI_ID.matcher(masked).replaceAll("[UPI]");
		masked = maskNumberMatches(masked, PHONE, 10, 15, "[PHONE]");
		return maskNumberMatches(masked, ACCOUNT_NUMBER, 8, 18, "[ACCOUNT]");
	}

	private String maskNumberMatches(String message, Pattern pattern, int minDigits, int maxDigits,
			String replacement) {
		Matcher matcher = pattern.matcher(message);
		StringBuffer masked = new StringBuffer();
		while (matcher.find()) {
			String match = matcher.group();
			int digitCount = match.replaceAll("\\D", "").length();
			String value = digitCount >= minDigits && digitCount <= maxDigits ? replacement : match;
			matcher.appendReplacement(masked, Matcher.quoteReplacement(value));
		}
		matcher.appendTail(masked);
		return masked.toString();
	}
}
