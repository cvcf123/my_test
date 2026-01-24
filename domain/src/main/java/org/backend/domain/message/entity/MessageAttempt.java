package org.backend.domain.message.entity;

import java.time.LocalDateTime;

import org.backend.domain.common.entity.BaseEntity;
import org.backend.domain.message.type.MessageAttemptStatus;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "message_attempt")
public class MessageAttempt extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attempt_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @Column(name = "attempt_no")
    private Long attemptNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "status")
    private MessageAttemptStatus status;

    // ✅ ADDED: DB 설계에 존재(provider)
    @Column(nullable = true, length = 30, name = "provider")
    private String provider;

    @Column(nullable = true, length = 80, name = "provider_message_id")
    private String providerMessageId;

    @Lob
    @Column(name = "request_payload")
    private String requestPayload;

    @Column(nullable = true, name = "http_status")
    private Integer httpStatus;

    @Column(nullable = true, length = 50, name = "fail_code")
    private String failCode;

    @Column(nullable = true, length = 255, name = "fail_reason")
    private String failReason;

    @Column(name = "requested_at")
    private LocalDateTime requestedAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    // ✅ CHANGED: provider 파라미터 추가
    public static MessageAttempt attempting(Message message, long attemptNo, String provider, String payload) {
        MessageAttempt a = new MessageAttempt();
        a.message = message;
        a.attemptNo = attemptNo;
        a.provider = provider;
        a.status = MessageAttemptStatus.ATTEMPTING;
        a.requestPayload = payload;
        a.requestedAt = LocalDateTime.now();
        return a;
    }
    
 // ✅ 추가 (3개 인자 오버로드)
    public static MessageAttempt attempting(Message message, long attemptNo, String requestPayload) {
        return attempting(message, attemptNo, "mock", requestPayload);
    }
    

    public void success(String providerMessageId, int httpStatus) {
        this.status = MessageAttemptStatus.SUCCESS;
        this.providerMessageId = providerMessageId;
        this.httpStatus = httpStatus;
        this.respondedAt = LocalDateTime.now();
    }

    public void fail(String failCode, String failReason, Integer httpStatus) {
        this.status = MessageAttemptStatus.FAIL;
        this.failCode = failCode;
        this.failReason = failReason;
        this.httpStatus = httpStatus;
        this.respondedAt = LocalDateTime.now();
    }
}
