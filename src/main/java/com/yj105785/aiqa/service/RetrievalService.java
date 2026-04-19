package com.yj105785.aiqa.service;

import com.yj105785.aiqa.service.support.ScoredChunk;
import java.util.List;

public interface RetrievalService {

    List<ScoredChunk> retrieve(String question, Integer topK);
}
