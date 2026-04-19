package com.yj105785.aiqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ChatRequest(
        @NotBlank String sessionId,
        @NotBlank String question,
        @Positive Integer topK,
        Boolean stream
) {
}
