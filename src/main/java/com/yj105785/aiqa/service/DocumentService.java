package com.yj105785.aiqa.service;

import com.yj105785.aiqa.dto.DocumentImportRequest;
import com.yj105785.aiqa.dto.DocumentImportResponse;

public interface DocumentService {

    DocumentImportResponse importDocument(DocumentImportRequest request);
}
