package org.backend.billing.message.dto.response;

import org.backend.domain.template.entity.Template;

public record TemplateResponse(
        Long id,
        String name,
        String channel,
        int version,
        String updatedAt
) {
    public static TemplateResponse from(Template t) {
        return new TemplateResponse(
                t.getId(),
                t.getName(),
                t.getChannelType().name(),
                t.getVersion(),
                t.getUpdatedAt() == null ? null : t.getUpdatedAt().toString()
        );
    }
}