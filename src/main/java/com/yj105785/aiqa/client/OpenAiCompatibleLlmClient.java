package com.yj105785.aiqa.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yj105785.aiqa.config.AiqaProperties;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Component
@ConditionalOnProperty(prefix = "aiqa.mock", name = "enabled", havingValue = "false", matchIfMissing = true)
public class OpenAiCompatibleLlmClient implements LlmClient {

    private final ObjectMapper objectMapper;

    @Qualifier("llmWebClient")
    private final WebClient llmWebClient;
    private final AiqaProperties properties;

    public OpenAiCompatibleLlmClient(ObjectMapper objectMapper, @Qualifier("llmWebClient") WebClient llmWebClient,
                                     AiqaProperties properties) {
        this.objectMapper = objectMapper;
        this.llmWebClient = llmWebClient;
        this.properties = properties;
    }

    @Override
    public String complete(String prompt) {
        JsonNode response = llmWebClient.post()
                .uri("/chat/completions")
                .bodyValue(new ChatCompletionRequest(properties.llm().model(), false, properties.llm().temperature(), prompt))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .blockOptional()
                .orElseThrow(() -> new IllegalStateException("Chat completion response is empty."));
        return response.path("choices").path(0).path("message").path("content").asText("");
    }

    @Override
    public Flux<String> stream(String prompt) {
        return llmWebClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(new ChatCompletionRequest(properties.llm().model(), true, properties.llm().temperature(), prompt))
                .retrieve()
                .bodyToFlux(String.class)
                .flatMap(this::parseStreamChunk);
    }

    private Flux<String> parseStreamChunk(String raw) {
        return Flux.fromStream(raw.lines())
                .map(String::trim)
                .filter(line -> line.startsWith("data:"))
                .map(line -> line.substring(5).trim())
                .filter(line -> !line.isBlank())
                .filter(line -> !"[DONE]".equals(line))
                .map(this::extractDelta)
                .filter(delta -> !delta.isBlank());
    }

    private String extractDelta(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            return node.path("choices").path(0).path("delta").path("content").asText("");
        } catch (Exception exception) {
            return "";
        }
    }

    private record ChatCompletionRequest(String model, boolean stream, double temperature, List<Message> messages) {
        private ChatCompletionRequest(String model, boolean stream, double temperature, String prompt) {
            this(model, stream, temperature, List.of(
                    new Message("system", SYSTEM_PROMPT),
                    new Message("user", prompt)
            ));
        }
    }

    private record Message(String role, String content) {
    }

    private static final String SYSTEM_PROMPT = """
            You are an enterprise knowledge base assistant.
            Answer strictly from the supplied document snippets.
            If the snippets do not contain enough evidence, answer:
            根据当前提供的文档，无法确定该问题的答案。
            """;
}
