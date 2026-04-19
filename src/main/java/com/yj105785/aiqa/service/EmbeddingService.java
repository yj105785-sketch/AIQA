package com.yj105785.aiqa.service;

import java.util.List;

public interface EmbeddingService {

    List<float[]> embedDocuments(List<String> texts);

    float[] embedQuery(String text);
}
