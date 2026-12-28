package com.scamshield.ScamShieldAIapp.dto;

import java.util.List;

public record ScreenshotCheckResponse(ScreenshotVerdict verdict, List<String> flags, String nextStep) {
}
