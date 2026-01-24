package org.backend.billing.message.Test3Controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.backend.billing.message.controller.MessageController;
import org.backend.billing.message.service.MessageService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MessageController.class)
class MessageControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MessageService messageService;

    @Test
    @DisplayName("POST /messages/mock/email - 이메일 mock 발송")
    void sendEmailMock() throws Exception {
        // given
        Map<String, Object> svcResult = Map.of("messageId", 5001L, "status", "PENDING");
        when(messageService.sendEmailMock(org.mockito.ArgumentMatchers.any()))
                .thenReturn(svcResult);

        // when & then
        mockMvc.perform(post("/messages/mock/email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "clientRequestId": "req-1",
                              "email": "user1@test.com",
                              "subject": "hello",
                              "content": "world"
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.messageId").value(5001))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    @DisplayName("POST /messages/mock/sms - SMS mock 발송")
    void sendSmsMock() throws Exception {
        // given
        Map<String, Object> svcResult = Map.of("messageId", 5002L, "status", "PENDING");
        when(messageService.sendSmsMock(org.mockito.ArgumentMatchers.any()))
                .thenReturn(svcResult);

        // when & then
        mockMvc.perform(post("/messages/mock/sms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "clientRequestId": "req-2",
                              "phone": "01012345678",
                              "content": "hi"
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.messageId").value(5002))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    @DisplayName("GET /messages - 목록 조회(쿼리 파라미터 포함)")
    void list() throws Exception {
        // given
        List<Map<String, Object>> svcResult = List.of(
                Map.of("id", 5001L, "status", "SUCCESS", "channel", "EMAIL", "provider", "mock-smtp",
                       "to", "user1@test.com", "templateId", 12, "createdAt", "2026-01-23T14:24:14"),
                Map.of("id", 5002L, "status", "RETRY", "channel", "SMS", "provider", "mock-sms-gw",
                       "to", "010-****-1234", "templateId", 7, "createdAt", "2026-01-23T14:24:14")
        );

        when(messageService.list(eq("SUCCESS"), eq("EMAIL"), eq("user1@test.com")))
                .thenReturn(svcResult);

        // when & then
        mockMvc.perform(get("/messages")
                        .param("status", "SUCCESS")
                        .param("channel", "EMAIL")
                        .param("q", "user1@test.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].id").value(5001))
                .andExpect(jsonPath("$.data[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$.data[0].to").value("user1@test.com"));
    }

    @Test
    @DisplayName("GET /messages/{messageId} - 상세 조회")
    void getMessage() throws Exception {
        // given
        Map<String, Object> svcResult = Map.of(
                "id", 5001L,
                "status", "SUCCESS",
                "channel", "EMAIL",
                "provider", "mock-smtp",
                "to", "user1@test.com",
                "templateId", 12,
                "createdAt", "2026-01-23T14:24:14",
                "payload", "{\"userName\":\"민석\",\"amount\":\"34800\"}",
                "attempts", List.of(
                        Map.of("no", 1, "status", "FAIL", "http", 429, "providerMsgId", "x-1", "at", "2026-01-23T14:21:47"),
                        Map.of("no", 2, "status", "RETRY", "http", 0, "providerMsgId", "-", "at", "2026-01-23T14:25:47")
                )
        );

        when(messageService.getMessage(5001L)).thenReturn(svcResult);

        // when & then
        mockMvc.perform(get("/messages/{messageId}", 5001L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(5001))
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.attempts").isArray())
                .andExpect(jsonPath("$.data.attempts[0].no").value(1));
    }
}