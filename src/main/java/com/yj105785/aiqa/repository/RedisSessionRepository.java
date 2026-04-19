package com.yj105785.aiqa.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yj105785.aiqa.model.ChatMessage;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RedisSessionRepository implements SessionRepository {

    private static final String MESSAGE_KEY_PREFIX = "rag:session:messages:";
    private static final String SUMMARY_KEY_PREFIX = "rag:session:summary:";
    private static final String META_KEY_PREFIX = "rag:session:meta:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisSessionRepository(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void appendMessage(ChatMessage message) {
        redisTemplate.opsForList().rightPush(messageKey(message.sessionId()), writeJson(message));
        redisTemplate.opsForHash().put(META_KEY_PREFIX + message.sessionId(), "updatedAt", message.timestamp().toString());
        redisTemplate.opsForHash().increment(META_KEY_PREFIX + message.sessionId(), "messageCount", 1);
    }

    @Override
    public List<ChatMessage> findMessages(String sessionId) {
        List<String> values = redisTemplate.opsForList().range(messageKey(sessionId), 0, -1);
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream().map(this::readJson).toList();
    }

    @Override
    public Optional<String> findSummary(String sessionId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(SUMMARY_KEY_PREFIX + sessionId));
    }

    @Override
    public void saveSummary(String sessionId, String summary) {
        redisTemplate.opsForValue().set(SUMMARY_KEY_PREFIX + sessionId, summary);
    }

    @Override
    public void clearSession(String sessionId) {
        redisTemplate.delete(List.of(messageKey(sessionId), SUMMARY_KEY_PREFIX + sessionId, META_KEY_PREFIX + sessionId));
    }

    private String messageKey(String sessionId) {
        return MESSAGE_KEY_PREFIX + sessionId;
    }

    private String writeJson(ChatMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private ChatMessage readJson(String json) {
        try {
            return objectMapper.readValue(json, ChatMessage.class);
        } catch (JsonProcessingException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
