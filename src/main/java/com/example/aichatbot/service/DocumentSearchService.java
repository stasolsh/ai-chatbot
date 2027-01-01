package com.example.aichatbot.service;

import com.example.aichatbot.dto.DocumentSearchResult;
import com.example.aichatbot.dto.UserAccessContext;

public sealed interface DocumentSearchService permits  DocumentSearchServiceImpl {
    String findRelevantContext(String question);
    DocumentSearchResult search(String question, UserAccessContext accessContext);
}
