package com.yj105785.aiqa.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@ConditionalOnProperty(prefix = "aiqa.mock", name = "enabled", havingValue = "true")
public class MockLlmClient implements LlmClient {

    private static final Pattern CHUNK_PATTERN = Pattern.compile("\\[chunkId=(.*?)]\\s*(.+?)(?=\\n\\[chunkId=|\\n\\[当前问题]|$)", Pattern.DOTALL);

    @Override
    public String complete(String prompt) {
        String answer = extractAnswer(prompt);
        if (answer.isBlank()) {
            return "根据当前提供的文档，无法确定该问题的答案。";
        }
        return "根据文档内容，" + answer;
    }

    @Override
    public Flux<String> stream(String prompt) {
        String answer = complete(prompt);
        return Flux.fromArray(answer.split("(?<=.{12})"))
                .filter(part -> !part.isBlank());
    }

    private String extractAnswer(String prompt) {
        Matcher matcher = CHUNK_PATTERN.matcher(prompt);
        if (!matcher.find()) {
            return "";
        }
        String chunkText = matcher.group(2).trim().replaceAll("\\s+", " ");
        if (chunkText.length() <= 80) {
            return chunkText;
        }
        return chunkText.substring(0, 80) + "...";
    }
}
