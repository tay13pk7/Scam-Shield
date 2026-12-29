package com.scamshield.ScamShieldAIapp.dto.message;

public record ScamCheckResponse(ScamVerdict verdict, String risk, String reason, String nextStep) {
}
