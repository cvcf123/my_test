package org.backend.billing.message.Test3Controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.backend.billing.message.controller.TimeController;
import org.backend.billing.message.dto.request.TimeUpdateRequest;
import org.backend.billing.message.service.MessageService;
import org.backend.billing.message.service.TimeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultHandlers;

@WebMvcTest(TimeController.class)
@AutoConfigureMockMvc(addFilters = false)
class TimeControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean TimeService timeService;
    @MockitoBean MessageService messageService;

    @Test
    @DisplayName("GET /messages/time/users/{userId}/dnd - DND 설정 조회")
    void getDnd() throws Exception {
        when(timeService.get(10L)).thenReturn(Map.of(
                "userId", 10L,
                "startTime", "22:00",
                "endTime", "08:00",
                "enabled", true
        ));

        mockMvc.perform(get("/messages/time/users/{userId}/dnd", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(timeService).get(10L);
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("PUT /messages/time/users/{userId}/dnd - 유저 DND 설정 업데이트")
    void updateDnd() throws Exception {
        when(timeService.update(eq(10L), any(TimeUpdateRequest.class)))
                .thenReturn(Map.of("updated", true));

        String body = """
            { "startTime": "22:00", "endTime": "08:00", "enabled": true }
            """;

        mockMvc.perform(put("/messages/time/users/{userId}/dnd", 10L)
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andDo(MockMvcResultHandlers.print()) // ✅ 500 원인 콘솔 출력
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(timeService).update(eq(10L), any(TimeUpdateRequest.class));
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("POST /messages/time/users/{userId}/dnd/enable - DND ON")
    void enable() throws Exception {
        when(timeService.enable(10L)).thenReturn(Map.of("enabled", true));

        mockMvc.perform(post("/messages/time/users/{userId}/dnd/enable", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(timeService).enable(10L);
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("POST /messages/time/users/{userId}/dnd/disable - DND OFF")
    void disable() throws Exception {
        when(timeService.disable(10L)).thenReturn(Map.of("enabled", false));

        mockMvc.perform(post("/messages/time/users/{userId}/dnd/disable", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(timeService).disable(10L);
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("GET /messages/time/users/{userId}/dnd/queue - QUEUED 건수")
    void queueStatus() throws Exception {
        when(messageService.queueStatusByUser(10L)).thenReturn(Map.of("queuedCount", 2));

        mockMvc.perform(get("/messages/time/users/{userId}/dnd/queue", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(messageService).queueStatusByUser(10L);
        verifyNoInteractions(timeService);
    }

    @Test
    @DisplayName("POST /messages/time/users/{userId}/dnd/release-and-flush - disable 후 flush")
    void releaseAndFlush() throws Exception {
        when(timeService.disable(10L)).thenReturn(Map.of("enabled", false));
        when(messageService.flushQueuedByUser(10L)).thenReturn(Map.of("flushed", 3));

        mockMvc.perform(post("/messages/time/users/{userId}/dnd/release-and-flush", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        var order = inOrder(timeService, messageService);
        order.verify(timeService).disable(10L);
        order.verify(messageService).flushQueuedByUser(10L);
    }

    @Test
    @DisplayName("POST /messages/time/users/{userId}/dnd/flush - DND active면 안내")
    void flushOnly_whenDndActive() throws Exception {
        when(timeService.isDndNow(10L)).thenReturn(true);
        when(messageService.queueStatusByUser(10L)).thenReturn(Map.of("queuedCount", 5));

        mockMvc.perform(post("/messages/time/users/{userId}/dnd/flush", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.flushed").value(0))
                .andExpect(jsonPath("$.data.queuedLeft").value(5));

        verify(timeService).isDndNow(10L);
        verify(messageService).queueStatusByUser(10L);
        verify(messageService, never()).flushQueuedByUser(10L);
    }

    @Test
    @DisplayName("POST /messages/time/users/{userId}/dnd/flush - DND inactive면 flush 수행")
    void flushOnly_whenDndInactive() throws Exception {
        when(timeService.isDndNow(10L)).thenReturn(false);
        when(messageService.flushQueuedByUser(10L)).thenReturn(Map.of("flushed", 2));

        mockMvc.perform(post("/messages/time/users/{userId}/dnd/flush", 10L))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));

        verify(timeService).isDndNow(10L);
        verify(messageService).flushQueuedByUser(10L);
    }
}