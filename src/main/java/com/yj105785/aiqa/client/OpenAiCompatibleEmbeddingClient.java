package com.yj105785.aiqa.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.yj105785.aiqa.config.AiqaProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@ConditionalOnProperty(prefix = "aiqa.mock", name = "enabled", havingValue = "false", matchIfMissing = true)
public class OpenAiCompatibleEmbeddingClient implements EmbeddingClient {

    private final AiqaProperties properties;

    @Qualifier("embeddingWebClient")
    private final WebClient embeddingWebClient;

    public OpenAiCompatibleEmbeddingClient(AiqaProperties properties, @Qualifier("embeddingWebClient") WebClient embeddingWebClient) {
        this.properties = properties;
        this.embeddingWebClient = embeddingWebClient;
    }

    @Override
    public List<float[]> embed(List<String> inputs) {
        JsonNode response = embeddingWebClient.post()
                .uri("/embeddings")
                .bodyValue(new EmbeddingRequest(properties.embedding().model(), inputs))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .blockOptional()
                .orElseThrow(() -> new IllegalStateException("Embedding response is empty."));

        List<float[]> embeddings = new ArrayList<>();
        for (JsonNode item : response.path("data")) {
            JsonNode embeddingNode = item.path("embedding");
            float[] vector = new float[embeddingNode.size()];
            for (int i = 0; i < embeddingNode.size(); i++) {
                vector[i] = embeddingNode.get(i).floatValue();
            }
            embeddings.add(vector);
        }
        return embeddings;
    }

    private record EmbeddingRequest(String model, List<String> input) {
    }
}
