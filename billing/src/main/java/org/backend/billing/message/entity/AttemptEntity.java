package org.backend.billing.message.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "message_attempt")
public class AttemptEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private MessageEntity message;

    @Column(nullable = false)
    private int attemptNo;

    @Column(nullable = false, length = 20)
    private String status; // ATTEMPTING / SUCCESS / FAIL

    private String provider;
    private String providerMessageId;
    private Integer httpStatus;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public AttemptEntity() {}

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }

    // getters/setters
    public Long getId() { return id; }
    public MessageEntity getMessage() { return message; }
    public void setMessage(MessageEntity message) { this.message = message; }
    public int getAttemptNo() { return attemptNo; }
    public void setAttemptNo(int attemptNo) { this.attemptNo = attemptNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public Integer getHttpStatus() { return httpStatus; }
    public void setHttpStatus(Integer httpStatus) { this.httpStatus = httpStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}