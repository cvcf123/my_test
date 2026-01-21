package org.backend.billing.message.dto.request;

public record RetryPolicyUpdateRequest(
        Integer maxAttempts,
        Long baseDelayMillis,
        Double backoffMultiplier,
        Long timeoutMillis,      // ✅ 추가
        Double emailFailRate
) {}