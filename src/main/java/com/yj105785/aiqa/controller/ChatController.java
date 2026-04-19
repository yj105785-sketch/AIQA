package com.yj105785.aiqa.controller;

import com.yj105785.aiqa.dto.ApiResponse;
import com.yj105785.aiqa.dto.ChatCompletionResponse;
import com.yj105785.aiqa.dto.ChatHistoryResponse;
import com.yj105785.aiqa.dto.ChatRequest;
import com.yj105785.aiqa.dto.SessionClearResponse;
import com.yj105785.aiqa.service.ChatService;
import com.yj105785.aiqa.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;
    private final SessionService sessionService;

    public ChatController(ChatService chatService, SessionService sessionService) {
        this.chatService = chatService;
        this.sessionService = sessionService;
    }

    @PostMapping("/completions")
    public Object complete(@Valid @RequestBody ChatRequest request) {
        if (Boolean.TRUE.equals(request.stream())) {
            return chatService.streamChat(request);
        }
        ChatCompletionResponse response = chatService.completeChat(request);
        return ApiResponse.success(response);
    }

    @GetMapping("/history/{sessionId}")
    public ApiResponse<ChatHistoryResponse> history(@PathVariable String sessionId) {
        return ApiResponse.success(sessionService.getHistory(sessionId));
    }

    @DeleteMapping("/session/{sessionId}")
    public ApiResponse<SessionClearResponse> clear(@PathVariable String sessionId) {
        return ApiResponse.success(sessionService.clearSession(sessionId));
    }
}
