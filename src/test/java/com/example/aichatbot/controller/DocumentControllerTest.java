package com.example.aichatbot.controller;

import com.example.aichatbot.config.SecurityConfig;
import com.example.aichatbot.dto.DocumentUploadResponse;
import com.example.aichatbot.service.DocumentIngestionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJsonTesters;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@ExtendWith(SpringExtension.class)
@WebMvcTest(DocumentController.class)
@AutoConfigureJsonTesters
@ActiveProfiles("test")
public class DocumentControllerTest {
    private static final DocumentUploadResponse DOCUMENT_UPLOAD_RESPONSE = new DocumentUploadResponse(
            "oracle_sql_1z0_071_cheatsheet.pdf",
            4961,
            3105,
            "Oracle SQL 1Z0-071 Exam Cheat Sheet"
    );
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private DocumentIngestionServiceImpl documentIngestionService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    public void shouldVerifyDocumentUploadEndpoint() throws Exception {
        when(documentIngestionService.ingest(any(MultipartFile.class))).thenReturn(DOCUMENT_UPLOAD_RESPONSE);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Hello from test file".getBytes()
        );
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .with(jwt()
                                .jwt(jwt -> jwt
                                        .subject("admin1")
                                        .claim("realm_access", Map.of(
                                                "roles", List.of("ADMIN")
                                        )))
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_ADMIN")
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value(DOCUMENT_UPLOAD_RESPONSE.fileName()))
                .andExpect(jsonPath("$.size").value(DOCUMENT_UPLOAD_RESPONSE.size()))
                .andExpect(jsonPath("$.characters").value(DOCUMENT_UPLOAD_RESPONSE.characters()))
                .andExpect(jsonPath("$.preview").value(DOCUMENT_UPLOAD_RESPONSE.preview()));
    }

    @Test
    void shouldRejectDocumentUploadForRegularUser()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Test content".getBytes()
        );

        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )))
                .andExpect(status().isForbidden());

        verifyNoInteractions(documentIngestionService);
    }
}
