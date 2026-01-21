package org.backend.billing.message.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.backend.billing.common.exception.ApiException;
import org.backend.billing.common.exception.ErrorCode;
import org.backend.billing.message.dto.request.TemplateCreateRequest;
import org.backend.billing.message.dto.request.TemplatePreviewRequest;
import org.backend.billing.message.dto.request.TemplateUpdateRequest;
import org.backend.billing.message.entity.Channel;
import org.backend.billing.message.entity.TemplateEntity;
import org.backend.billing.message.repository.TemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;

    public TemplateService(TemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Transactional
    public InMemoryStores.Template create(TemplateCreateRequest req) {
        Channel ch = parseChannel(req.channel());

        TemplateEntity e = new TemplateEntity();
        e.setName(req.name());
        e.setChannel(ch);
        e.setSubjectTemplate(req.subjectTemplate());
        e.setBodyTemplate(req.bodyTemplate());
        e.setAllowedVariables(Optional.ofNullable(req.allowedVariables()).orElse(List.of()));
        e.setVersion(1);

        TemplateEntity saved = templateRepository.save(e);
        return toRecord(saved);
    }

    @Transactional
    public InMemoryStores.Template update(TemplateUpdateRequest req) {
        TemplateEntity e = templateRepository.findById(req.templateId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "template not found: " + req.templateId()));

        if (req.name() != null) e.setName(req.name());
        if (req.subjectTemplate() != null) e.setSubjectTemplate(req.subjectTemplate());
        if (req.bodyTemplate() != null) e.setBodyTemplate(req.bodyTemplate());
        if (req.allowedVariables() != null) e.setAllowedVariables(req.allowedVariables());

        e.setVersion(e.getVersion() + 1);

        // dirty checking으로 자동 반영(Transactional)
        return toRecord(e);
    }

    @Transactional
    public void delete(Long templateId) {
        if (!templateRepository.existsById(templateId)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "template not found: " + templateId);
        }
        templateRepository.deleteById(templateId);
    }

    @Transactional(readOnly = true)
    public Map<String, String> preview(TemplatePreviewRequest req) {
        TemplateEntity e = templateRepository.findById(req.templateId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "template not found: " + req.templateId()));

        List<String> allowed = e.getAllowedVariables();
        Map<String, String> vars = Optional.ofNullable(req.variables()).orElse(Map.of());
        validateVariables(allowed, vars);

        String subject = e.getSubjectTemplate() == null ? null : apply(e.getSubjectTemplate(), vars);
        String body = apply(e.getBodyTemplate(), vars);

        return Map.of(
                "templateId", String.valueOf(e.getId()),
                "version", String.valueOf(e.getVersion()),
                "subject", subject == null ? "" : subject,
                "body", body
        );
    }

    private InMemoryStores.Template toRecord(TemplateEntity e) {
        // entity(Channel) -> InMemoryStores.Channel 변환
        InMemoryStores.Channel ch = InMemoryStores.Channel.valueOf(e.getChannel().name());

        return new InMemoryStores.Template(
                e.getId(),
                e.getName(),
                ch,
                e.getSubjectTemplate(),
                e.getBodyTemplate(),
                e.getAllowedVariables(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    private void validateVariables(List<String> allowed, Map<String, String> vars) {
        for (String k : vars.keySet()) {
            if (!allowed.contains(k)) {
                throw new ApiException(ErrorCode.BAD_REQUEST, "not allowed variable: " + k);
            }
        }
        for (String k : allowed) {
            if (!vars.containsKey(k)) {
                throw new ApiException(ErrorCode.BAD_REQUEST, "missing variable: " + k);
            }
        }
    }

    private String apply(String template, Map<String, String> vars) {
        String out = template;
        for (var e : vars.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }

    private Channel parseChannel(String s) {
        try {
            return Channel.valueOf(s.toUpperCase());
        } catch (Exception e) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "invalid channel: " + s);
        }
    }
}