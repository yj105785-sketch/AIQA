package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.client.EmbeddingClient;
import com.yj105785.aiqa.service.EmbeddingService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DefaultEmbeddingService implements EmbeddingService {

    private final EmbeddingClient embeddingClient;

    public DefaultEmbeddingService(EmbeddingClient embeddingClient) {
        this.embeddingClient = embeddingClient;
    }

    @Override
    public List<float[]> embedDocuments(List<String> texts) {
        return embeddingClient.embed(texts);
    }

    @Override
    public float[] embedQuery(String text) {
        return embeddingClient.embed(List.of(text)).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Query embedding is empty."));
    }
}
