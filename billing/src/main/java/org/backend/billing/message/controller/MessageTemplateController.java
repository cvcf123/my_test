package org.backend.billing.message.controller;

import java.util.List;
import java.util.Map;

import org.backend.billing.common.ApiResponse;
import org.backend.billing.message.dto.request.TemplateCreateRequest;
import org.backend.billing.message.dto.request.TemplatePreviewRequest;
import org.backend.billing.message.dto.request.TemplateUpdateRequest;
import org.backend.billing.message.service.TemplateService;
import org.backend.domain.template.entity.Template;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/messages/template")
public class MessageTemplateController {

    private final TemplateService templateService;

    public MessageTemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public ApiResponse<List<Template>> list() {
        return ApiResponse.ok(templateService.list());
    }

    @PostMapping
    public ApiResponse<Template> create(@RequestBody TemplateCreateRequest req) {
        return ApiResponse.ok(templateService.create(req));
    }

    @PatchMapping("/{templateId}")
    public ApiResponse<Template> update(
            @PathVariable("templateId") Long templateId,
            @RequestBody TemplateUpdateRequest req
    ) {
        return ApiResponse.ok(templateService.update(templateId, req));
    }

    @DeleteMapping("/{templateId}")
    public ApiResponse<Map<String, Object>> delete(
            @PathVariable("templateId") Long templateId
    ) {
        templateService.delete(templateId);
        return ApiResponse.ok(Map.of("deleted", true, "templateId", templateId));
    }

    // ✅ 프론트 "미리보기 실행"
    @PostMapping("/preview")
    public ApiResponse<Map<String, String>> preview(@RequestBody TemplatePreviewRequest req) {
        return ApiResponse.ok(templateService.preview(req));
    }
}