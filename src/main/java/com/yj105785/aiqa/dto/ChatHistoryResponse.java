package com.yj105785.aiqa.dto;

import com.yj105785.aiqa.model.ChatMessage;
import java.util.List;

public record ChatHistoryResponse(String sessionId, String summary, List<ChatMessage> history) {
}
