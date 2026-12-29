package com.scamshield.ScamShieldAIapp.service.message;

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
	private static final Pattern INDIAN_MOBILE = Pattern.compile("(?:91|0)?[6-9]\\d{9}");
	private static final Pattern TOLL_FREE = Pattern.compile("(?:1800|1860)\\d{6,11}");
	private static final Pattern REFERENCE_LABEL = Pattern.compile(
			"(?i)(?:\\bUPI\\s+REF|\\bREF|\\bUTR|\\bTXN\\s+ID)\\s*[:#-]?\\s*$");

	public List<String> findPhoneNumbers(String message) {
		String searchable = EMAIL.matcher(message).replaceAll(" ");
		searchable = UPI_ID.matcher(searchable).replaceAll(" ");
		Matcher matcher = PHONE.matcher(searchable);
		List<String> phoneNumbers = new ArrayList<>();
		while (matcher.find()) {
			if (isPhoneNumber(matcher.group(), searchable, matcher.start())) {
				phoneNumbers.add(matcher.group());
			}
		}
		return phoneNumbers;
	}

	public String mask(String message) {
		String masked = EMAIL.matcher(message).replaceAll("[EMAIL]");
		masked = UPI_ID.matcher(masked).replaceAll("[UPI]");
		masked = maskPhoneNumbers(masked);
		return maskNumberMatches(masked, ACCOUNT_NUMBER, 8, 18, "[ACCOUNT]");
	}

	private String maskPhoneNumbers(String message) {
		Matcher matcher = PHONE.matcher(message);
		StringBuffer masked = new StringBuffer();
		while (matcher.find()) {
			String value = isPhoneNumber(matcher.group(), message, matcher.start())
					? "[PHONE]" : matcher.group();
			matcher.appendReplacement(masked, Matcher.quoteReplacement(value));
		}
		matcher.appendTail(masked);
		return masked.toString();
	}

	private boolean isPhoneNumber(String number, String message, int start) {
		if (REFERENCE_LABEL.matcher(message.substring(0, start).stripTrailing()).find()) {
			return false;
		}
		String digits = number.replaceAll("\\D", "");
		if (INDIAN_MOBILE.matcher(digits).matches() || TOLL_FREE.matcher(digits).matches()) {
			return true;
		}
		return number.startsWith("+") && digits.length() >= 8 && digits.length() <= 15;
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
