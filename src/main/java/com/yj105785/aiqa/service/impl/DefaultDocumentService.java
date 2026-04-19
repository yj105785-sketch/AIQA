package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.dto.DocumentImportRequest;
import com.yj105785.aiqa.dto.DocumentImportResponse;
import com.yj105785.aiqa.model.ChunkData;
import com.yj105785.aiqa.repository.ChunkRepository;
import com.yj105785.aiqa.service.ChunkService;
import com.yj105785.aiqa.service.DocumentService;
import com.yj105785.aiqa.service.EmbeddingService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DefaultDocumentService implements DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DefaultDocumentService.class);

    private final ChunkService chunkService;
    private final EmbeddingService embeddingService;
    private final ChunkRepository chunkRepository;

    public DefaultDocumentService(ChunkService chunkService, EmbeddingService embeddingService, ChunkRepository chunkRepository) {
        this.chunkService = chunkService;
        this.embeddingService = embeddingService;
        this.chunkRepository = chunkRepository;
    }

    @Override
    public DocumentImportResponse importDocument(DocumentImportRequest request) {
        log.info("document.import.start documentId={}", request.documentId());
        chunkRepository.deleteByDocumentId(request.documentId());
        List<String> chunkContents = chunkService.chunk(request);
        List<float[]> embeddings = embeddingService.embedDocuments(chunkContents);
        List<ChunkData> chunks = new ArrayList<>(chunkContents.size());
        Instant now = Instant.now();
        for (int i = 0; i < chunkContents.size(); i++) {
            chunks.add(new ChunkData(
                    request.documentId() + "-" + UUID.randomUUID(),
                    request.documentId(),
                    request.title(),
                    chunkContents.get(i),
                    i,
                    embeddings.get(i),
                    now
            ));
        }
        chunkRepository.saveAll(request.documentId(), chunks);
        log.info("document.import.done documentId={} chunkCount={}", request.documentId(), chunks.size());
        return new DocumentImportResponse(request.documentId(), chunks.size());
    }
}
