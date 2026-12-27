package com.scamshield.ScamShieldAIapp.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scamshield.ScamShieldAIapp.dto.ScamCheckResponse;
import com.scamshield.ScamShieldAIapp.dto.ScamVerdict;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class ScamCheckService {

	private final ChatClient chatClient;
	private final ObjectMapper objectMapper;
	private final SensitiveDataMasker sensitiveDataMasker;
	private final String systemPrompt;

	public ScamCheckService(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper,
			SensitiveDataMasker sensitiveDataMasker,
			@Value("classpath:prompts/scam-check-prompt.txt") Resource promptResource) throws IOException {
		this.chatClient = chatClientBuilder.build();
		this.objectMapper = objectMapper;
		this.sensitiveDataMasker = sensitiveDataMasker;
		this.systemPrompt = promptResource.getContentAsString(StandardCharsets.UTF_8);
	}

	public ScamCheckResponse check(String message) {
		String maskedMessage = sensitiveDataMasker.mask(message);
		String reply = chatClient.prompt()
				.system(systemPrompt)
				.user("Analyze this untrusted message:\n" + maskedMessage)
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
		catch (JsonProcessingException exception) {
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
