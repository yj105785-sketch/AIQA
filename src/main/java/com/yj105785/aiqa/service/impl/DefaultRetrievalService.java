package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.config.AiqaProperties;
import com.yj105785.aiqa.model.ChunkData;
import com.yj105785.aiqa.repository.ChunkRepository;
import com.yj105785.aiqa.service.EmbeddingService;
import com.yj105785.aiqa.service.RetrievalService;
import com.yj105785.aiqa.service.support.CosineSimilarity;
import com.yj105785.aiqa.service.support.ScoredChunk;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DefaultRetrievalService implements RetrievalService {

    private final AiqaProperties properties;
    private final EmbeddingService embeddingService;
    private final ChunkRepository chunkRepository;

    public DefaultRetrievalService(AiqaProperties properties, EmbeddingService embeddingService, ChunkRepository chunkRepository) {
        this.properties = properties;
        this.embeddingService = embeddingService;
        this.chunkRepository = chunkRepository;
    }

    @Override
    public List<ScoredChunk> retrieve(String question, Integer topK) {
        int requestedTopK = topK == null ? properties.retrieval().defaultTopK() : topK;
        int effectiveTopK = Math.min(requestedTopK, properties.retrieval().maxTopK());
        float[] queryEmbedding = embeddingService.embedQuery(question);
        return chunkRepository.findAll().stream()
                .map(chunk -> new ScoredChunk(chunk, CosineSimilarity.compute(queryEmbedding, chunk.embedding())))
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(effectiveTopK)
                .toList();
    }
}
