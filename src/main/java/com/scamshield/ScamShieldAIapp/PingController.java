package com.scamshield.ScamShieldAIapp;

import java.util.concurrent.TimeUnit;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PingController {

	private final ChatClient chatClient;

	public PingController(ChatClient.Builder chatClientBuilder) {
		this.chatClient = chatClientBuilder.build();
	}

	@GetMapping("/ping")
	public PingResponse ping() {
		long startTime = System.nanoTime();
		String answer = chatClient.prompt()
				.user("What do you know about ScamShield?")
				.call()
				.content();
		long timeTakenMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
		return new PingResponse(answer, timeTakenMs);
	}

	public record PingResponse(String answer, long timeTakenMs) {
	}
}
