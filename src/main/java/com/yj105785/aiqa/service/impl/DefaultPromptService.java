package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.model.ChatMessage;
import com.yj105785.aiqa.service.PromptService;
import com.yj105785.aiqa.service.support.ScoredChunk;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DefaultPromptService implements PromptService {

    @Override
    public String buildPrompt(String summary, List<ChatMessage> recentMessages, List<ScoredChunk> chunks, String question) {
        StringBuilder builder = new StringBuilder();
        builder.append("[历史摘要]\n")
                .append(summary == null || summary.isBlank() ? "无" : summary)
                .append("\n\n[最近对话]\n");

        if (recentMessages.isEmpty()) {
            builder.append("无\n");
        } else {
            for (ChatMessage message : recentMessages) {
                builder.append(message.role()).append(": ").append(message.content()).append('\n');
            }
        }

        builder.append("\n[知识片段]\n");
        for (ScoredChunk chunk : chunks) {
            builder.append("[chunkId=")
                    .append(chunk.chunk().chunkId())
                    .append(", score=")
                    .append(String.format("%.4f", chunk.score()))
                    .append("]\n")
                    .append(chunk.chunk().content())
                    .append("\n\n");
        }

        builder.append("[当前问题]\n").append(question);
        return builder.toString();
    }
}
