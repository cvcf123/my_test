package org.backend.billing.message.Test3Controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.backend.billing.message.controller.RetryPolicyController;
import org.backend.billing.message.dto.request.RetryPolicyUpdateRequest;
import org.backend.billing.message.service.RetryPolicyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RetryPolicyController.class)
@AutoConfigureMockMvc(addFilters = false)
class RetryPolicyControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean RetryPolicyService retryPolicyService;

    @Test
    @DisplayName("GET /messages/retry-policy - 현재 정책 조회")
    void getPolicy_ok() throws Exception {
        when(retryPolicyService.get()).thenReturn(Map.of(
                "maxAttempts", 3,
                "baseDelayMillis", 300,
                "backoffMultiplier", 2.0,
                "emailFailRate", 0.01
        ));

        mockMvc.perform(get("/messages/retry-policy"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.maxAttempts").value(3));

        verify(retryPolicyService).get();
    }

    @Test
    @DisplayName("PATCH /messages/retry-policy - 일부 필드 업데이트")
    void updatePolicy_partial_ok() throws Exception {
        when(retryPolicyService.update(any(RetryPolicyUpdateRequest.class)))
                .thenReturn(Map.of(
                        "maxAttempts", 5,
                        "baseDelayMillis", 2000,
                        "backoffMultiplier", 2.5,
                        "emailFailRate", 0.02
                ));

        String body = """
            {
              "maxAttempts": 5,
              "baseDelayMillis": 2000,
              "backoffMultiplier": 2.5,
              "emailFailRate": 0.02
            }
            """;

        mockMvc.perform(patch("/messages/retry-policy")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.maxAttempts").value(5))
                .andExpect(jsonPath("$.data.baseDelayMillis").value(2000));

        verify(retryPolicyService).update(any(RetryPolicyUpdateRequest.class));
    }
}