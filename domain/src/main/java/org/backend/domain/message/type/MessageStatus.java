package org.backend.domain.message.type;

public enum MessageStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED,
    DND_HOLD,
    
 // ✅ [ADD] DB 설계서에 있는 상태
    CANCELED,
    DUPLICATE,
    SKIPPED
}