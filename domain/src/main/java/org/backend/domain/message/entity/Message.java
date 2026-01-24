package org.backend.domain.message.entity;

import java.time.LocalDateTime;

import org.backend.domain.common.entity.BaseEntity;
import org.backend.domain.invoice.entity.Invoice;
import org.backend.domain.message.type.ChannelType;
import org.backend.domain.message.type.MessageStatus;
import org.backend.domain.template.entity.Template;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "message",
        indexes = {
            @Index(name = "idx_message_invoice_id", columnList = "invoice_id")
        })
public class Message extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long id;
    
    public void dndHold(LocalDateTime nextAvailableAt) {
        // DND 기능을 “동작”까지 안 해도 되면 최소로 이렇게만
        this.availableAt = nextAvailableAt;
        this.status = MessageStatus.PENDING; // 또는 너희 정책에 맞는 상태
    } 
    // ✅ CHANGED(임시): 메시지 플랫폼 단독 동작 위해 nullable=true
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = true)
    private Invoice invoice;

    // ✅ CHANGED(임시): template_id는 DB설계상 nullable이므로 nullable=true가 더 자연스러움
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = true)
    private Template template;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "channel_type")
    private ChannelType channelType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "status")
    private MessageStatus status;

    @Column(nullable = false, unique = true, length = 255, name = "dedup_key")
    private String dedupKey;

    @Column(nullable = false, length = 255, name = "correlation_id")
    private String correlationId;

    // ✅ ADDED: 프론트 목록의 "To" 표시용
    @Column(nullable = true, length = 255, name = "destination")
    private String destination;

    @Builder.Default
    @Column(nullable = false, name = "retry_count")
    private Integer retryCount = 0;

    @Builder.Default
    @Column(nullable = false, name = "max_retry")
    private Integer maxRetry = 3;

    @Column(nullable = true, name = "available_at")
    private LocalDateTime availableAt;

    @Column(nullable = true, name = "sent_at")
    private LocalDateTime sentAt;

    public void markPending() { this.status = MessageStatus.PENDING; }
    public void markSending() { this.status = MessageStatus.SENDING; }

    public void markSent() {
        this.status = MessageStatus.SENT;
        this.sentAt = LocalDateTime.now();
    }

    public void markFail() { this.status = MessageStatus.FAILED; }

    public void increaseRetry() { this.retryCount++; }

    public void switchChannel(ChannelType channelType) { this.channelType = channelType; }
}

