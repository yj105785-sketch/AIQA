package com.yj105785.aiqa.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "aiqa")
public record AiqaProperties(
        Mock mock,
        Retrieval retrieval,
        Chunking chunking,
        Embedding embedding,
        Llm llm
) {
    public record Mock(
            boolean enabled
    ) {
    }

    public record Retrieval(
            @Min(1) int defaultTopK,
            @Min(1) int maxTopK,
            @Min(1) int recentMessagePairs
    ) {
    }

    public record Chunking(
            @Min(50) int maxChunkChars,
            @Min(0) int overlapChars
    ) {
    }

    public record Embedding(
            @NotBlank String baseUrl,
            @NotBlank String apiKey,
            @NotBlank String model,
            @Min(1) int dimensions
    ) {
    }

    public record Llm(
            @NotBlank String baseUrl,
            @NotBlank String apiKey,
            @NotBlank String model,
            double temperature
    ) {
    }
}
