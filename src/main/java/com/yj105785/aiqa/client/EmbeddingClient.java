package com.yj105785.aiqa.client;

import java.util.List;

public interface EmbeddingClient {

    List<float[]> embed(List<String> inputs);
}
