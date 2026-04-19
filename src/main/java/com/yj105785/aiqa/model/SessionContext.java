package com.yj105785.aiqa.model;

import java.time.Instant;
import java.util.List;

public record SessionContext(
        String sessionId,
        String summary,
        List<ChatMessage> messages,
        Instant updatedAt
) {
}
