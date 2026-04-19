package com.yj105785.aiqa.model;

import java.time.Instant;

public record ChunkData(
        String chunkId,
        String documentId,
        String title,
        String content,
        int seq,
        float[] embedding,
        Instant createdAt
) {
}
