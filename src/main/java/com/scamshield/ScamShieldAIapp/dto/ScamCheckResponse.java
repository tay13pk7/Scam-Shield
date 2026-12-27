package com.scamshield.ScamShieldAIapp.dto;

public record ScamCheckResponse(ScamVerdict verdict, String risk, String reason, String nextStep) {
}
