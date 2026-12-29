package com.scamshield.ScamShieldAIapp.service.message;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.scamshield.ScamShieldAIapp.dto.message.ScamCheckResponse;
import com.scamshield.ScamShieldAIapp.dto.message.ScamVerdict;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class ScamCheckService {

	private final ChatClient chatClient;
	private final ObjectMapper objectMapper;
	private final SensitiveDataMasker sensitiveDataMasker;
	private final OfficialBankNumberChecker officialBankNumberChecker;
	private final String systemPrompt;

	public ScamCheckService(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper,
			SensitiveDataMasker sensitiveDataMasker, OfficialBankNumberChecker officialBankNumberChecker,
			@Value("classpath:prompts/scam-check-prompt.txt") Resource promptResource) throws IOException {
		this.chatClient = chatClientBuilder.build();
		this.objectMapper = objectMapper;
		this.sensitiveDataMasker = sensitiveDataMasker;
		this.officialBankNumberChecker = officialBankNumberChecker;
		this.systemPrompt = promptResource.getContentAsString(StandardCharsets.UTF_8);
	}

	public ScamCheckResponse check(String message) {
		var phoneStatuses = officialBankNumberChecker.describe(sensitiveDataMasker.findPhoneNumbers(message));
		String maskedMessage = sensitiveDataMasker.mask(message);
		String phoneStatus = phoneStatuses.isEmpty() ? ""
				: "Phone number status in message order:\n- " + String.join("\n- ", phoneStatuses) + "\n\n";
		String finalPrompt = phoneStatus + "Analyze this untrusted message:\n" + maskedMessage;
		System.out.println("SENT TO AI: " + finalPrompt);
		String reply = chatClient.prompt()
				.system(systemPrompt)
				.user(finalPrompt)
				.call()
				.content();
		return parseResponse(reply);
	}

	private ScamCheckResponse parseResponse(String reply) {
		if (reply == null || reply.isBlank()) {
			return notSure();
		}
		try {
			ScamCheckResponse response = objectMapper.readValue(reply, ScamCheckResponse.class);
			if (response == null || response.verdict() == null || isBlank(response.risk())
					|| isBlank(response.reason()) || isBlank(response.nextStep())) {
				return notSure();
			}
			return response;
		}
		catch (JacksonException exception) {
			return notSure();
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private ScamCheckResponse notSure() {
		return new ScamCheckResponse(ScamVerdict.NOT_SURE, "UNKNOWN",
				"The message could not be reliably assessed.",
				"Do not share personal or financial information; verify through an official channel.");
	}
}
