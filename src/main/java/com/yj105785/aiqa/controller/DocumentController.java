package com.yj105785.aiqa.controller;

import com.yj105785.aiqa.dto.ApiResponse;
import com.yj105785.aiqa.dto.DocumentImportRequest;
import com.yj105785.aiqa.dto.DocumentImportResponse;
import com.yj105785.aiqa.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/document")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/import")
    public ApiResponse<DocumentImportResponse> importDocument(@Valid @RequestBody DocumentImportRequest request) {
        return ApiResponse.success(documentService.importDocument(request));
    }
}
