package com.yj105785.aiqa.client;

import com.yj105785.aiqa.config.AiqaProperties;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "aiqa.mock", name = "enabled", havingValue = "true")
public class MockEmbeddingClient implements EmbeddingClient {

    private final int dimensions;

    public MockEmbeddingClient(AiqaProperties properties) {
        this.dimensions = properties.embedding().dimensions();
    }

    @Override
    public List<float[]> embed(List<String> inputs) {
        List<float[]> vectors = new ArrayList<>(inputs.size());
        for (String input : inputs) {
            vectors.add(embedSingle(input));
        }
        return vectors;
    }

    private float[] embedSingle(String input) {
        float[] vector = new float[dimensions];
        byte[] bytes = input.toLowerCase().getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            int index = i % dimensions;
            vector[index] += (bytes[i] & 0xff) / 255.0f;
        }
        return vector;
    }
}
