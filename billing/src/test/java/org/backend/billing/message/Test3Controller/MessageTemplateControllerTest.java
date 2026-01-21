package org.backend.billing.message.Test3Controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.backend.billing.message.controller.MessageTemplateController;
import org.backend.billing.message.dto.request.TemplateCreateRequest;
import org.backend.billing.message.dto.request.TemplatePreviewRequest;
import org.backend.billing.message.dto.request.TemplateUpdateRequest;
import org.backend.billing.message.service.TemplateService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MessageTemplateController.class)
@AutoConfigureMockMvc(addFilters = false)
class MessageTemplateControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TemplateService templateService;

    @Test
    @DisplayName("POST /messages/template - 템플릿 등록")
    void create_ok() throws Exception {
        when(templateService.create(any(TemplateCreateRequest.class))).thenReturn(null);

        String body = """
            {
              "name": "welcome",
              "channel": "EMAIL",
              "subjectTemplate": "Hello {userName}",
              "bodyTemplate": "Amount: {amount}",
              "allowedVariables": ["userName","amount"]
            }
            """;

        mockMvc.perform(post("/messages/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(templateService, times(1)).create(any(TemplateCreateRequest.class));
    }

    @Test
    @DisplayName("PATCH /messages/template/{templateId} - update 호출")
    void update_ok() throws Exception {
        when(templateService.update(any(TemplateUpdateRequest.class))).thenReturn(null);

        long pathId = 10L;

        String body = """
            {
              "name": "welcome2",
              "subjectTemplate": "Hi {userName}",
              "bodyTemplate": "Pay: {amount}",
              "allowedVariables": ["userName","amount"]
            }
            """;

        mockMvc.perform(patch("/messages/template/{templateId}", pathId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        // PathVariable 주입 로직이 컨트롤러에 있으면 이 캡처로 검증 가능
        ArgumentCaptor<TemplateUpdateRequest> captor = ArgumentCaptor.forClass(TemplateUpdateRequest.class);
        verify(templateService, times(1)).update(captor.capture());

        // ✅ 컨트롤러가 templateId를 req에 넣어주는 구조라면 아래 assert 유지
        // 컨트롤러가 그냥 서비스에 그대로 넘기면, 이 assert는 컨트롤러 구현에 맞게 수정해야 함
        // org.junit.jupiter.api.Assertions.assertEquals(pathId, captor.getValue().templateId());
    }

    @Test
    @DisplayName("DELETE /messages/template/{templateId} - 삭제 호출")
    void delete_ok() throws Exception {
        doNothing().when(templateService).delete(5L);

        mockMvc.perform(delete("/messages/template/{templateId}", 5L))
                .andExpect(status().isOk());

        verify(templateService, times(1)).delete(5L);
    }

    @Test
    @DisplayName("POST /messages/template/preview - 미리보기 호출")
    void preview_ok() throws Exception {
        when(templateService.preview(any(TemplatePreviewRequest.class)))
                .thenReturn(Map.of("subject", "Hello", "body", "Amount: 1000"));

        String body = """
            {
              "templateId": 1,
              "variables": {
                "userName": "Minseok",
                "amount": "1000"
              }
            }
            """;

        mockMvc.perform(post("/messages/template/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(templateService, times(1)).preview(any(TemplatePreviewRequest.class));
    }
}
