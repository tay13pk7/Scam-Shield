package com.scamshield.ScamShieldAIapp.dto;

import jakarta.validation.constraints.NotBlank;

public record ScamCheckRequest(@NotBlank String message) {
}
