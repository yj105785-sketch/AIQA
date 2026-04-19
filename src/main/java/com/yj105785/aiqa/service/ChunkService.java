package com.yj105785.aiqa.service;

import com.yj105785.aiqa.dto.DocumentImportRequest;
import java.util.List;

public interface ChunkService {

    List<String> chunk(DocumentImportRequest request);
}
