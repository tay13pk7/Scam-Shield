package com.scamshield.ScamShieldAIapp.service.screenshot;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

import com.scamshield.ScamShieldAIapp.dto.screenshot.PaymentScreenshotExtraction;
import com.scamshield.ScamShieldAIapp.dto.screenshot.ScreenshotCheckResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class PaymentScreenshotService {

	private final ChatClient chatClient;
	private final ObjectMapper objectMapper;
	private final PaymentScreenshotChecks checks;
	private final UtrHashStore utrHashStore;
	private final String visionModel;
	private final String systemPrompt;

	public PaymentScreenshotService(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper,
			PaymentScreenshotChecks checks, UtrHashStore utrHashStore,
			@Value("${scam-check.vision-model}") String visionModel,
			@Value("classpath:prompts/payment-screenshot-prompt.txt") Resource promptResource) throws IOException {
		this.chatClient = chatClientBuilder.build();
		this.objectMapper = objectMapper;
		this.checks = checks;
		this.utrHashStore = utrHashStore;
		this.visionModel = visionModel;
		this.systemPrompt = promptResource.getContentAsString(StandardCharsets.UTF_8);
	}

	public ScreenshotCheckResponse check(byte[] image, MediaType mediaType, BigDecimal expectedAmount) {
		Resource imageResource = new ByteArrayResource(image) {
			@Override
			public String getFilename() {
				return mediaType.equals(MediaType.IMAGE_PNG) ? "receipt.png" : "receipt.jpg";
			}
		};
		String reply = chatClient.prompt()
				.system(systemPrompt)
				.user(user -> user.text("Extract the requested transaction fields from this image.")
						.media(mediaType, imageResource))
				.options(OpenAiChatOptions.builder().model(visionModel))
				.call()
				.content();

		PaymentScreenshotExtraction extraction = parse(reply);
		Optional<PaymentScreenshotChecks.ValidatedPayment> payment = checks.parse(extraction);
		if (payment.isEmpty()) {
			return checks.notSure();
		}
		PaymentScreenshotChecks.ValidatedPayment parsed = payment.get();
		boolean duplicateUtr = utrHashStore.alreadySeen(parsed.utr());
		return checks.evaluate(parsed, expectedAmount, duplicateUtr, LocalDate.now());
	}

	public boolean isVisionModelConfigured() {
		return visionModel != null && !visionModel.isBlank();
	}

	private PaymentScreenshotExtraction parse(String reply) {
		if (reply == null || reply.isBlank()) {
			return null;
		}
		try {
			return objectMapper.readValue(reply, PaymentScreenshotExtraction.class);
		}
		catch (JacksonException exception) {
			return null;
		}
	}
}
