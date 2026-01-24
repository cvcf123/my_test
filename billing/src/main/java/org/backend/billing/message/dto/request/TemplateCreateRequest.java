package org.backend.billing.message.dto.request;

import java.util.List;

public record TemplateCreateRequest(
        String name,
        String channel,               // "EMAIL" | "SMS" | "PUSH"
        String subjectTemplate,
        String bodyTemplate,
        List<String> allowedVariables
) {}