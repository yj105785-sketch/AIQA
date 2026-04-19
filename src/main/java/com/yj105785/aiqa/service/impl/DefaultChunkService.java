package com.yj105785.aiqa.service.impl;

import com.yj105785.aiqa.config.AiqaProperties;
import com.yj105785.aiqa.dto.DocumentImportRequest;
import com.yj105785.aiqa.service.ChunkService;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
public class DefaultChunkService implements ChunkService {

    private final AiqaProperties properties;

    public DefaultChunkService(AiqaProperties properties) {
        this.properties = properties;
    }

    @Override
    public List<String> chunk(DocumentImportRequest request) {
        String normalized = request.content()
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .trim();

        List<String> result = new ArrayList<>();
        for (String section : normalized.split("\\n\\s*\\n+")) {
            if (StringUtils.isBlank(section)) {
                continue;
            }
            splitSection(section.strip(), result);
        }
        return result;
    }

    private void splitSection(String section, List<String> result) {
        int maxChunkChars = properties.chunking().maxChunkChars();
        if (section.length() <= maxChunkChars) {
            result.add(section);
            return;
        }
        String[] sentences = section.split("(?<=[。！？；;.!?])|\\n");
        StringBuilder current = new StringBuilder();
        for (String sentence : sentences) {
            String candidate = sentence.strip();
            if (candidate.isEmpty()) {
                continue;
            }
            if (current.length() > 0 && current.length() + candidate.length() > maxChunkChars) {
                result.add(current.toString().strip());
                current = new StringBuilder(overlapTail(current.toString()));
            }
            current.append(candidate);
            if (!candidate.endsWith("\n")) {
                current.append('\n');
            }
        }
        if (current.length() > 0) {
            result.add(current.toString().strip());
        }
    }

    private String overlapTail(String text) {
        int overlap = Math.min(properties.chunking().overlapChars(), text.length());
        return overlap == 0 ? "" : text.substring(text.length() - overlap);
    }
}
