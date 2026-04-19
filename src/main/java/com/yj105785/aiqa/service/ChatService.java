package com.yj105785.aiqa.service;

import com.yj105785.aiqa.dto.ChatCompletionResponse;
import com.yj105785.aiqa.dto.ChatRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface ChatService {

    ChatCompletionResponse completeChat(ChatRequest request);

    SseEmitter streamChat(ChatRequest request);
}
