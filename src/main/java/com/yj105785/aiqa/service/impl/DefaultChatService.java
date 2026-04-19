package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.client.LlmClient;
import com.yj105785.aiqa.dto.ChatCompletionResponse;
import com.yj105785.aiqa.dto.ChatRequest;
import com.yj105785.aiqa.dto.ChunkReference;
import com.yj105785.aiqa.model.ChatMessage;
import com.yj105785.aiqa.service.ChatService;
import com.yj105785.aiqa.service.PromptService;
import com.yj105785.aiqa.service.RetrievalService;
import com.yj105785.aiqa.service.SessionService;
import com.yj105785.aiqa.service.support.ScoredChunk;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class DefaultChatService implements ChatService {

    private static final String NO_ANSWER = "根据当前提供的文档，无法确定该问题的答案。";
    private static final Logger log = LoggerFactory.getLogger(DefaultChatService.class);

    private final RetrievalService retrievalService;
    private final PromptService promptService;
    private final SessionService sessionService;
    private final LlmClient llmClient;

    public DefaultChatService(RetrievalService retrievalService, PromptService promptService,
                              SessionService sessionService, LlmClient llmClient) {
        this.retrievalService = retrievalService;
        this.promptService = promptService;
        this.sessionService = sessionService;
        this.llmClient = llmClient;
    }

    @Override
    public ChatCompletionResponse completeChat(ChatRequest request) {
        ChatExecution execution = prepareExecution(request);
        if (execution.references().isEmpty()) {
            persistAssistantMessage(execution.sessionId(), NO_ANSWER);
            return new ChatCompletionResponse(execution.sessionId(), NO_ANSWER, execution.references());
        }
        String answer = llmClient.complete(execution.prompt());
        persistAssistantMessage(execution.sessionId(), answer);
        return new ChatCompletionResponse(
                execution.sessionId(),
                answer,
                execution.references()
        );
    }

    @Override
    public SseEmitter streamChat(ChatRequest request) {
        ChatExecution execution = prepareExecution(request);
        SseEmitter emitter = new SseEmitter(0L);
        if (execution.references().isEmpty()) {
            persistAssistantMessage(execution.sessionId(), NO_ANSWER);
            try {
                emitter.send(SseEmitter.event().data(new StreamDelta(NO_ANSWER)));
                emitter.send(SseEmitter.event().data(new StreamDone(true)));
            } catch (IOException exception) {
                emitter.completeWithError(exception);
                return emitter;
            }
            emitter.complete();
            return emitter;
        }
        StringBuilder answerBuilder = new StringBuilder();
        AtomicBoolean completed = new AtomicBoolean(false);

        llmClient.stream(execution.prompt())
                .doOnNext(delta -> {
                    answerBuilder.append(delta);
                    try {
                        emitter.send(SseEmitter.event().data(new StreamDelta(delta)));
                    } catch (IOException exception) {
                        throw new RuntimeException(exception);
                    }
                })
                .doOnComplete(() -> {
                    String answer = answerBuilder.toString();
                    persistAssistantMessage(execution.sessionId(), answer);
                    try {
                        emitter.send(SseEmitter.event().data(new StreamDone(true)));
                    } catch (IOException exception) {
                        throw new RuntimeException(exception);
                    }
                    completed.set(true);
                    emitter.complete();
                })
                .doOnError(error -> {
                    log.error("chat.stream.error sessionId={}", execution.sessionId(), error);
                    try {
                        emitter.send(SseEmitter.event().name("error").data(new StreamError("llm stream interrupted")));
                    } catch (IOException ignored) {
                        log.debug("chat.stream.error.send.failed sessionId={}", execution.sessionId());
                    }
                    emitter.completeWithError(error);
                })
                .subscribe();

        emitter.onCompletion(() -> {
            if (!completed.get()) {
                log.info("chat.stream.closed sessionId={} before complete", execution.sessionId());
            }
        });
        return emitter;
    }

    private ChatExecution prepareExecution(ChatRequest request) {
        ChatMessage userMessage = new ChatMessage(request.sessionId(), "user", request.question(), Instant.now());
        sessionService.append(userMessage);
        List<ScoredChunk> chunks = retrievalService.retrieve(request.question(), request.topK());
        String prompt = promptService.buildPrompt(
                sessionService.getSummary(request.sessionId()),
                sessionService.getRecentMessages(request.sessionId()),
                chunks,
                request.question()
        );
        List<ChunkReference> references = chunks.stream()
                .map(chunk -> new ChunkReference(chunk.chunk().chunkId(), chunk.score()))
                .toList();
        return new ChatExecution(request.sessionId(), prompt, references);
    }

    private void persistAssistantMessage(String sessionId, String answer) {
        sessionService.append(new ChatMessage(sessionId, "assistant", answer, Instant.now()));
    }

    private record ChatExecution(String sessionId, String prompt, List<ChunkReference> references) {
    }

    private record StreamDelta(String delta) {
    }

    private record StreamDone(boolean done) {
    }

    private record StreamError(String message) {
    }
}
