package com.yj105785.aiqa.repository;

import com.yj105785.aiqa.model.ChunkData;
import java.util.List;

public interface ChunkRepository {

    void saveAll(String documentId, List<ChunkData> chunks);

    List<ChunkData> findAll();

    void deleteByDocumentId(String documentId);
}
