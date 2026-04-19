package com.yj105785.aiqa.service.support;

public final class CosineSimilarity {

    private CosineSimilarity() {
    }

    public static double compute(float[] left, float[] right) {
        if (left.length != right.length) {
            throw new IllegalArgumentException("Embedding dimensions do not match.");
        }
        double dot = 0.0d;
        double leftNorm = 0.0d;
        double rightNorm = 0.0d;
        for (int i = 0; i < left.length; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        if (leftNorm == 0.0d || rightNorm == 0.0d) {
            return 0.0d;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }
}
