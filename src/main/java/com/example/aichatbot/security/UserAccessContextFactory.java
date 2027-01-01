package com.example.aichatbot.security;

import com.example.aichatbot.dto.UserAccessContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class UserAccessContextFactory {

    public UserAccessContext create(Jwt jwt) {
        List<String> groups = jwt.getClaimAsStringList("groups");

        return new UserAccessContext(
                jwt.getSubject(),
                groups == null ? Set.of() : Set.copyOf(groups)
        );
    }
}
