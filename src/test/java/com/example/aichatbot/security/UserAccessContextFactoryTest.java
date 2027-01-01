package com.example.aichatbot.security;

import com.example.aichatbot.dto.UserAccessContext;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserAccessContextFactoryTest {

    private final UserAccessContextFactory factory =
            new UserAccessContextFactory();

    @Test
    void shouldExtractUserIdAndGroups() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("userId1")
                .claim("groups", List.of(
                        "/developers",
                        "/engineering"
                ))
                .build();
        UserAccessContext result = factory.create(jwt);

        assertEquals("userId1", result.userId());
        assertEquals(
                Set.of("/developers", "/engineering"),
                result.groups()
        );
    }

    @Test
    void shouldReturnEmptyGroupsWhenClaimIsMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("userId1")
                .build();

        UserAccessContext result = factory.create(jwt);

        assertEquals("userId1", result.userId());
        assertEquals(Set.of(), result.groups());
    }

    @Test
    void shouldRemoveDuplicateGroups() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("userId1")
                .claim("groups", List.of(
                        "/developers",
                        "/developers"
                ))
                .build();

        UserAccessContext result = factory.create(jwt);

        assertEquals(
                Set.of("/developers"),
                result.groups()
        );
    }
}
