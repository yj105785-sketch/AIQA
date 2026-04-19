package com.yj105785.aiqa.service;

import com.yj105785.aiqa.model.ChatMessage;
import com.yj105785.aiqa.service.support.ScoredChunk;
import java.util.List;

public interface PromptService {

    String buildPrompt(String summary, List<ChatMessage> recentMessages, List<ScoredChunk> chunks, String question);
}
