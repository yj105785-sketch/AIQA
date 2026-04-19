package com.yj105785.aiqa.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yj105785.aiqa.model.ChunkData;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RedisChunkRepository implements ChunkRepository {

    private static final String CHUNK_KEY_PREFIX = "rag:doc:chunk:";
    private static final String CHUNK_EMBEDDING_KEY_PREFIX = "rag:doc:chunk:embedding:";
    private static final String CHUNK_SET_KEY = "rag:doc:chunks";
    private static final String DOC_CHUNKS_KEY_PREFIX = "rag:doc:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisChunkRepository(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void saveAll(String documentId, List<ChunkData> chunks) {
        redisTemplate.executePipelined((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
            for (ChunkData chunk : chunks) {
                String chunkKey = CHUNK_KEY_PREFIX + chunk.chunkId();
                Map<byte[], byte[]> fields = new HashMap<>();
                fields.put(bytes("chunkId"), bytes(chunk.chunkId()));
                fields.put(bytes("documentId"), bytes(chunk.documentId()));
                fields.put(bytes("title"), bytes(chunk.title()));
                fields.put(bytes("content"), bytes(chunk.content()));
                fields.put(bytes("seq"), bytes(String.valueOf(chunk.seq())));
                fields.put(bytes("createdAt"), bytes(chunk.createdAt().toString()));
                connection.hashCommands().hMSet(bytes(chunkKey), fields);
                connection.stringCommands().set(bytes(CHUNK_EMBEDDING_KEY_PREFIX + chunk.chunkId()), bytes(writeJson(chunk.embedding())));
                connection.setCommands().sAdd(bytes(CHUNK_SET_KEY), bytes(chunk.chunkId()));
                connection.setCommands().sAdd(bytes(documentChunksKey(documentId)), bytes(chunk.chunkId()));
            }
            return null;
        });
    }

    @Override
    public List<ChunkData> findAll() {
        Set<String> ids = redisTemplate.opsForSet().members(CHUNK_SET_KEY);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<ChunkData> result = new ArrayList<>();
        for (String id : ids) {
            Map<Object, Object> fields = redisTemplate.opsForHash().entries(CHUNK_KEY_PREFIX + id);
            String embeddingJson = redisTemplate.opsForValue().get(CHUNK_EMBEDDING_KEY_PREFIX + id);
            if (fields.isEmpty() || embeddingJson == null) {
                continue;
            }
            result.add(new ChunkData(
                    asString(fields.get("chunkId")),
                    asString(fields.get("documentId")),
                    asString(fields.get("title")),
                    asString(fields.get("content")),
                    Integer.parseInt(asString(fields.get("seq"))),
                    readEmbedding(embeddingJson),
                    Instant.parse(asString(fields.get("createdAt")))
            ));
        }
        return result;
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        String docChunksKey = documentChunksKey(documentId);
        Set<String> chunkIds = redisTemplate.opsForSet().members(docChunksKey);
        if (chunkIds == null || chunkIds.isEmpty()) {
            return;
        }
        redisTemplate.executePipelined((org.springframework.data.redis.core.RedisCallback<Object>) connection -> {
            for (String chunkId : chunkIds) {
                connection.keyCommands().del(bytes(CHUNK_KEY_PREFIX + chunkId));
                connection.keyCommands().del(bytes(CHUNK_EMBEDDING_KEY_PREFIX + chunkId));
                connection.setCommands().sRem(bytes(CHUNK_SET_KEY), bytes(chunkId));
            }
            connection.keyCommands().del(bytes(docChunksKey));
            return null;
        });
    }

    private String documentChunksKey(String documentId) {
        return DOC_CHUNKS_KEY_PREFIX + documentId + ":chunks";
    }

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private String asString(Object value) {
        return value == null ? "" : value.toString();
    }

    private String writeJson(float[] embedding) {
        try {
            return objectMapper.writeValueAsString(embedding);
        } catch (JsonProcessingException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private float[] readEmbedding(String json) {
        try {
            return objectMapper.readValue(json, float[].class);
        } catch (JsonProcessingException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
