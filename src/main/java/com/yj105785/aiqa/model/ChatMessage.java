package com.yj105785.aiqa.model;

import java.time.Instant;

public record ChatMessage(
        String sessionId,
        String role,
        String content,
        Instant timestamp
) {
}
