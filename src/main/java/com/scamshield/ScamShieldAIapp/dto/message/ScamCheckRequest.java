package com.scamshield.ScamShieldAIapp.dto.message;

import jakarta.validation.constraints.NotBlank;

public record ScamCheckRequest(@NotBlank String message) {
}
