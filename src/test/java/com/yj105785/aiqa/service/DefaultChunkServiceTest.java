package com.yj105785.aiqa.service;

import com.yj105785.aiqa.config.AiqaProperties;
import com.yj105785.aiqa.dto.DocumentImportRequest;
import com.yj105785.aiqa.service.impl.DefaultChunkService;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultChunkServiceTest {

    @Test
    void shouldSplitLongParagraphIntoMultipleChunks() {
        DefaultChunkService service = new DefaultChunkService(properties());
        String content = """
                # Redis

                Redis is fast. Redis is in memory. Redis supports persistence. Redis supports replication.
                Redis has pub sub. Redis has transactions. Redis has streams. Redis has rich data structures.
                Redis is often used for caching. Redis can also be used for queues. Redis can be clustered.
                """;

        List<String> chunks = service.chunk(new DocumentImportRequest("doc-1", "Redis", content));

        assertTrue(chunks.size() >= 2);
        assertFalse(chunks.stream().anyMatch(String::isBlank));
    }

    private AiqaProperties properties() {
        return new AiqaProperties(
                new AiqaProperties.Mock(false),
                new AiqaProperties.Retrieval(3, 8, 3),
                new AiqaProperties.Chunking(80, 10),
                new AiqaProperties.Embedding("http://localhost", "test-key", "test-embedding", 4),
                new AiqaProperties.Llm("http://localhost", "test-key", "test-llm", 0.1d)
        );
    }
}
