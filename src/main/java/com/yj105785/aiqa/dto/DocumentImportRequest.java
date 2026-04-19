package com.yj105785.aiqa.dto;

import jakarta.validation.constraints.NotBlank;

public record DocumentImportRequest(
        @NotBlank String documentId,
        @NotBlank String title,
        @NotBlank String content
) {
}
