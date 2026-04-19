package com.yj105785.aiqa.repository;

import com.yj105785.aiqa.model.ChatMessage;
import java.util.List;
import java.util.Optional;

public interface SessionRepository {

    void appendMessage(ChatMessage message);

    List<ChatMessage> findMessages(String sessionId);

    Optional<String> findSummary(String sessionId);

    void saveSummary(String sessionId, String summary);

    void clearSession(String sessionId);
}
