package org.backend.billing.message.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "message_dedupe", uniqueConstraints = {
        @UniqueConstraint(name = "uk_client_request_id", columnNames = "clientRequestId")
})
public class DedupeEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String clientRequestId;

    private Long messageId;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected DedupeEntity() {}

    public DedupeEntity(String clientRequestId, Long messageId) {
        this.clientRequestId = clientRequestId;
        this.messageId = messageId;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getClientRequestId() { return clientRequestId; }
    public Long getMessageId() { return messageId; }
}