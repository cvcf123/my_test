package org.backend.billing.message.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.backend.billing.common.exception.ApiException;
import org.backend.billing.common.exception.ErrorCode;
import org.backend.billing.message.dto.request.TemplateCreateRequest;
import org.backend.billing.message.dto.request.TemplatePreviewRequest;
import org.backend.billing.message.dto.request.TemplateUpdateRequest;
import org.backend.domain.message.type.ChannelType;
import org.backend.domain.template.entity.Template;
import org.backend.domain.template.repository.TemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TemplateService(TemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Transactional(readOnly = true)
    public List<Template> list() {
        return templateRepository.findAll();
    }

    @Transactional
    public Template create(TemplateCreateRequest req) {
        ChannelType type = ChannelType.valueOf(req.channel().toUpperCase());
        String allowedJson = toJson(Optional.ofNullable(req.allowedVariables()).orElse(List.of()));

        // ✅ Template 엔티티에 create/update가 있다고 가정
        Template t = Template.create(
                req.name(),
                type,
                req.subjectTemplate(),
                req.bodyTemplate(),
                allowedJson
        );

        return templateRepository.save(t);
    }

    @Transactional
    public Template update(Long templateId, TemplateUpdateRequest req) {
        Integer id = toIntId(templateId);

        Template t = templateRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "template not found: " + templateId));

        String allowedJson = (req.allowedVariables() == null) ? null : toJson(req.allowedVariables());
        t.update(req.name(), req.subjectTemplate(), req.bodyTemplate(), allowedJson);
        return t;
    }

    @Transactional
    public void delete(Long templateId) {
        Integer id = toIntId(templateId);

        if (!templateRepository.existsById(id)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "template not found: " + templateId);
        }
        templateRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Map<String, String> preview(TemplatePreviewRequest req) {
        Integer id = toIntId(req.templateId());

        Template t = templateRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "template not found: " + req.templateId()));

        Map<String, String> vars = Optional.ofNullable(req.variables()).orElse(Map.of());
        List<String> allowed = fromJsonList(t.getAllowedVariablesJson());

        validateVariables(allowed, vars);

        String subject = t.getSubjectTemplate() == null ? "" : apply(t.getSubjectTemplate(), vars);
        String body = apply(t.getBodyTemplate(), vars);

        return Map.of(
                "templateId", String.valueOf(t.getId()),
                "version", String.valueOf(t.getVersion()),
                "subject", subject,
                "body", body
        );
    }

    private Integer toIntId(Long id) {
        if (id == null) throw new ApiException(ErrorCode.BAD_REQUEST, "templateId is required");
        if (id > Integer.MAX_VALUE) throw new ApiException(ErrorCode.BAD_REQUEST, "templateId is too large: " + id);
        return id.intValue();
    }

    private void validateVariables(List<String> allowed, Map<String, String> vars) {
        for (String k : vars.keySet()) {
            if (!allowed.contains(k)) throw new ApiException(ErrorCode.BAD_REQUEST, "not allowed variable: " + k);
        }
        for (String k : allowed) {
            if (!vars.containsKey(k)) throw new ApiException(ErrorCode.BAD_REQUEST, "missing variable: " + k);
        }
    }

    private String apply(String template, Map<String, String> vars) {
        String out = template;
        for (var e : vars.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return out;
    }

    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "json serialize failed"); }
    }

    private List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<List<String>>() {}); }
        catch (Exception e) { return List.of(); }
    }
}