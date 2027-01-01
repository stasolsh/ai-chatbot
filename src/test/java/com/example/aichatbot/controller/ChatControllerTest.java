package com.example.aichatbot.controller;

import com.example.aichatbot.config.SecurityConfig;
import com.example.aichatbot.dto.ChatApiResponse;
import com.example.aichatbot.dto.ChatRequest;
import com.example.aichatbot.dto.ChatResult;
import com.example.aichatbot.dto.UserAccessContext;
import com.example.aichatbot.security.UserAccessContextFactory;
import com.example.aichatbot.service.ChatServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJsonTesters;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

@Import({
        SecurityConfig.class,
        UserAccessContextFactory.class
})
@ExtendWith(SpringExtension.class)
@WebMvcTest(ChatController.class)
@ActiveProfiles("test")
@AutoConfigureJsonTesters
public class ChatControllerTest {
    private static final ChatResult CHAT_RESULT_OBJECT = new ChatResult("Any possible answer.", List.of());
    private static final String CHECK_RESULT = "Any possible answer.";
    private static final ChatRequest CHAT_REQUEST = new ChatRequest("stas", "My name");
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ChatServiceImpl chatServiceImpl;
    @MockitoBean
    private JwtDecoder jwtDecoder;
    @Autowired
    private JacksonTester<ChatRequest> chatRequestJacksonTester;
    @Autowired
    private JacksonTester<ChatApiResponse> checkEventJacksonList;

    @Test
    public void shouldVerifyChatEndpoint() throws Exception {
        when(chatServiceImpl.chatResult(
                new UserAccessContext("user1", Set.of()),
                CHAT_REQUEST.sessionId(),
                CHAT_REQUEST.message()
        )).thenReturn(CHAT_RESULT_OBJECT);
        MvcResult mvcResult = mockMvc.perform(
                        MockMvcRequestBuilders.post("/api/chat")
                                .with(jwt()
                                        .jwt(jwt -> jwt
                                                .subject("user1")
                                                .claim("roles", List.of("USER"))
                                        )
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_USER")
                                        )
                                )
                                .content(chatRequestJacksonTester.write(CHAT_REQUEST).getJson())
                                .contentType(APPLICATION_JSON)
                                .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();
        ChatApiResponse resultEvents = checkEventJacksonList.parseObject(mvcResult.getResponse().getContentAsString());

        assertEquals(CHECK_RESULT.toString(), resultEvents.answer());
    }

    @Test
    public void shouldVerifyClearMemory() throws Exception {
        String sessionId = "stas";
        String userId = "userId1";
        mockMvc.perform(delete("/api/chat/" + sessionId)
                        .with(jwt()
                                .jwt(jwt -> jwt
                                        .subject("userId1")
                                        .claim("roles", List.of("USER"))
                                )
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_USER")
                                )
                        ))

                .andExpect(status().isNoContent());
        verify(chatServiceImpl).clearMemory(userId, sessionId);

    }

    @Test
    void shouldStreamChatResponse() throws Exception {
        SseEmitter emitter = new SseEmitter();

        UserAccessContext accessContext =
                new UserAccessContext("userId1", Set.of());

        when(chatServiceImpl.stream(
                eq(accessContext),
                eq("user1"),
                eq("Hello")
        )).thenReturn(emitter);

        MvcResult result = mockMvc.perform(
                        get("/api/chat/stream")
                                .param("sessionId", "user1")
                                .param("message", "Hello")
                                .accept(MediaType.TEXT_EVENT_STREAM)
                                .with(jwt()
                                        .jwt(jwt -> jwt.subject("userId1"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_USER")
                                        )))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        emitter.send(SseEmitter.event()
                .name("token")
                .data("Hello"));

        emitter.complete();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello")));

        verify(chatServiceImpl).stream(
                accessContext,
                "user1",
                "Hello"
        );
    }
}
