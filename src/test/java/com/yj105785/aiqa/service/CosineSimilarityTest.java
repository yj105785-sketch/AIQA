package com.yj105785.aiqa.service;

import com.yj105785.aiqa.service.support.CosineSimilarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CosineSimilarityTest {

    @Test
    void shouldReturnOneForIdenticalVectors() {
        double score = CosineSimilarity.compute(new float[]{1.0f, 2.0f}, new float[]{1.0f, 2.0f});
        assertEquals(1.0d, score, 1e-6);
    }

    @Test
    void shouldPreferMoreSimilarVector() {
        double closer = CosineSimilarity.compute(new float[]{1.0f, 1.0f}, new float[]{0.9f, 0.8f});
        double farther = CosineSimilarity.compute(new float[]{1.0f, 1.0f}, new float[]{-1.0f, -1.0f});
        assertTrue(closer > farther);
    }
}
