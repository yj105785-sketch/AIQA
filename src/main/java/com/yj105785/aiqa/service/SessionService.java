package com.yj105785.aiqa.service;

import com.yj105785.aiqa.dto.ChatHistoryResponse;
import com.yj105785.aiqa.dto.SessionClearResponse;
import com.yj105785.aiqa.model.ChatMessage;
import java.util.List;

public interface SessionService {

    void append(ChatMessage message);

    List<ChatMessage> getRecentMessages(String sessionId);

    String getSummary(String sessionId);

    ChatHistoryResponse getHistory(String sessionId);

    SessionClearResponse clearSession(String sessionId);
}
