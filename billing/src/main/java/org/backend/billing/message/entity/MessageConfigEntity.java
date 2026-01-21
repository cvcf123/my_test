package org.backend.billing.message.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "message_config")
public class MessageConfigEntity {

    @Id
    private Long id; // 항상 1L

    // ===== RetryPolicy =====
    @Column(nullable = false)
    private int maxAttempts;

    @Column(nullable = false)
    private long baseDelayMillis;

    @Column(nullable = false)
    private double backoffMultiplier;

    @Column(nullable = false)
    private long timeoutMillis;

    @Column(nullable = false)
    private double emailFailRate;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected MessageConfigEntity() {}

    public static MessageConfigEntity defaultRow() {
        MessageConfigEntity c = new MessageConfigEntity();
        c.id = 1L;

        c.maxAttempts = 3;
        c.baseDelayMillis = 300;
        c.backoffMultiplier = 2.0;
        c.timeoutMillis = 3000;
        c.emailFailRate = 0.01;

        c.updatedAt = LocalDateTime.now();
        return c;
    }

    @PrePersist
    void onCreate() {
        if (id == null) id = 1L;
        if (updatedAt == null) updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public int getMaxAttempts() { return maxAttempts; }
    public long getBaseDelayMillis() { return baseDelayMillis; }
    public double getBackoffMultiplier() { return backoffMultiplier; }
    public long getTimeoutMillis() { return timeoutMillis; }
    public double getEmailFailRate() { return emailFailRate; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // (필요하면 setter 추가)
}

