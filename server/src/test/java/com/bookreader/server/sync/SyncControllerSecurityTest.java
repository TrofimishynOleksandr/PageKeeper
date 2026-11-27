package com.bookreader.server.sync;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import com.bookreader.server.common.GlobalExceptionHandler;
import com.bookreader.server.config.JwtProperties;
import com.bookreader.server.config.SecurityConfig;
import com.bookreader.server.security.JwtAuthenticationFilter;
import com.bookreader.server.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SyncController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties(JwtProperties.class)
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-test-secret-test-secret-123",
        "app.jwt.ttl=1h"})
class SyncControllerSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private SyncService syncService;

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(post("/api/sync").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithValidTokenReachesServiceWithUserId() throws Exception {
        UUID userId = UUID.randomUUID();
        String token = jwtService.issue(userId, "reader@example.com").token();
        when(syncService.sync(eq(userId), any())).thenReturn(new SyncResponse(123L, List.of(), List.of()));

        mvc.perform(post("/api/sync").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lastSyncAt\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serverTime").value(123));
        verify(syncService).sync(eq(userId), any());
    }

    @Test
    void invalidBookDataIsRejectedWithFieldErrors() throws Exception {
        String token = jwtService.issue(UUID.randomUUID(), "reader@example.com").token();
        String body = """
                {"books":[{"fingerprint":"not-a-hash","title":"","format":"PDF","position":-1,"progress":2,"updatedAt":1}]}
                """;

        mvc.perform(post("/api/sync").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['books[0].fingerprint']").exists())
                .andExpect(jsonPath("$.errors['books[0].format']").exists());
    }
}
