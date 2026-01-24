package org.backend.billing.message.Test3Controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.backend.billing.message.controller.MessageTemplateController;
import org.backend.billing.message.service.TemplateService;
import org.backend.domain.template.entity.Template;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MessageTemplateController.class)
class MessageTemplateControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean TemplateService templateService;

    @Test
    @DisplayName("GET /messages/template - 템플릿 목록")
    void list() throws Exception {
        // given
        Template t1 = Mockito.mock(Template.class);
        Template t2 = Mockito.mock(Template.class);
        when(templateService.list()).thenReturn(List.of(t1, t2));

        // when & then
        mockMvc.perform(get("/messages/template"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("POST /messages/template - 템플릿 생성")
    void create() throws Exception {
        // given
        Template created = Mockito.mock(Template.class);
        when(templateService.create(Mockito.any())).thenReturn(created);

        // when & then
        mockMvc.perform(post("/messages/template")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "name": "청구서 안내",
                              "channel": "EMAIL",
                              "subjectTemplate": "[{userName}] 청구서",
                              "bodyTemplate": "금액: {amount}",
                              "allowedVariables": ["userName", "amount"]
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").exists());
    }

    @Test
    @DisplayName("PATCH /messages/template/{templateId} - 템플릿 수정")
    void update() throws Exception {
        // given
        Template updated = Mockito.mock(Template.class);
        when(templateService.update(Mockito.eq(12L), Mockito.any())).thenReturn(updated);

        // when & then
        mockMvc.perform(patch("/messages/template/{templateId}", 12L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "name": "청구서 안내(수정)",
                              "subjectTemplate": "[{userName}] 청구서(수정)",
                              "bodyTemplate": "금액: {amount}",
                              "allowedVariables": ["userName","amount"]
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").exists());
    }

    @Test
    @DisplayName("DELETE /messages/template/{templateId} - 템플릿 삭제")
    void deleteTemplate() throws Exception {
        // service는 void라 별도 stubbing 불필요

        mockMvc.perform(delete("/messages/template/{templateId}", 12L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deleted").value(true))
                .andExpect(jsonPath("$.data.templateId").value(12));
    }

    @Test
    @DisplayName("POST /messages/template/preview - 미리보기 실행")
    void preview() throws Exception {
        // given
        when(templateService.preview(Mockito.any()))
                .thenReturn(Map.of(
                        "templateId", "12",
                        "version", "3",
                        "subject", "[민석] 청구서",
                        "body", "금액: 34800"
                ));

        // when & then
        mockMvc.perform(post("/messages/template/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "templateId": 12,
                              "variables": { "userName": "민석", "amount": "34800" }
                            }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.templateId").value("12"))
                .andExpect(jsonPath("$.data.subject").value("[민석] 청구서"))
                .andExpect(jsonPath("$.data.body").value("금액: 34800"));
    }
}