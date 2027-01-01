package com.example.aichatbot.dto;

import java.util.Objects;
import java.util.Set;

public record UserAccessContext(String userId, Set<String> groups) {
    public UserAccessContext{
        Objects.requireNonNull(userId, "userId must not be null");
        groups = Set.copyOf(groups);
    }
}
