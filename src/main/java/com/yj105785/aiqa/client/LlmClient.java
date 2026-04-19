package com.yj105785.aiqa.client;

import reactor.core.publisher.Flux;

public interface LlmClient {

    String complete(String prompt);

    Flux<String> stream(String prompt);
}
