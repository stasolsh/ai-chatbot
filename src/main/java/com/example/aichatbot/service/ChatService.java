package com.example.aichatbot.service;

import com.example.aichatbot.dto.ChatResult;
import com.example.aichatbot.dto.UserAccessContext;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface ChatService {

    String chat(
            UserAccessContext accessContext,
            String sessionId,
            String message
    );

    void clearMemory(
            String userId,
            String sessionId
    );

    SseEmitter stream(
            UserAccessContext accessContext,
            String sessionId,
            String message
    );

    ChatResult chatResult(
            UserAccessContext accessContext,
            String sessionId,
            String message
    );
}
