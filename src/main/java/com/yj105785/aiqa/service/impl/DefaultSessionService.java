package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.config.AiqaProperties;
import com.yj105785.aiqa.dto.ChatHistoryResponse;
import com.yj105785.aiqa.dto.SessionClearResponse;
import com.yj105785.aiqa.model.ChatMessage;
import com.yj105785.aiqa.repository.SessionRepository;
import com.yj105785.aiqa.service.SessionService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DefaultSessionService implements SessionService {

    private final AiqaProperties properties;
    private final SessionRepository sessionRepository;

    public DefaultSessionService(AiqaProperties properties, SessionRepository sessionRepository) {
        this.properties = properties;
        this.sessionRepository = sessionRepository;
    }

    @Override
    public void append(ChatMessage message) {
        sessionRepository.appendMessage(message);
    }

    @Override
    public List<ChatMessage> getRecentMessages(String sessionId) {
        List<ChatMessage> messages = sessionRepository.findMessages(sessionId);
        int maxMessages = properties.retrieval().recentMessagePairs() * 2;
        if (messages.size() <= maxMessages) {
            return messages;
        }
        return messages.subList(messages.size() - maxMessages, messages.size());
    }

    @Override
    public String getSummary(String sessionId) {
        return sessionRepository.findSummary(sessionId).orElse("");
    }

    @Override
    public ChatHistoryResponse getHistory(String sessionId) {
        return new ChatHistoryResponse(sessionId, getSummary(sessionId), sessionRepository.findMessages(sessionId));
    }

    @Override
    public SessionClearResponse clearSession(String sessionId) {
        sessionRepository.clearSession(sessionId);
        return new SessionClearResponse(sessionId);
    }
}
