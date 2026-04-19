package com.yj105785.aiqa.service.support;

import com.yj105785.aiqa.model.ChunkData;

public record ScoredChunk(ChunkData chunk, double score) {
}
