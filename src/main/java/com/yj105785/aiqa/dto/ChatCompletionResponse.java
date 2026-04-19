package com.yj105785.aiqa.dto;

import java.util.List;

public record ChatCompletionResponse(String sessionId, String answer, List<ChunkReference> references) {
}
