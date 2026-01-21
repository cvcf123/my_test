package org.backend.billing.message.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(
    name = "user_dnd_config",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_dnd_user",
            columnNames = "user_id"   // ✅ DB 컬럼명 기준으로 명시
        )
    }
)
public class UserDndConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ✅ 컬럼명 명시 (userId → user_id)
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected UserDndConfigEntity() {}

    public static UserDndConfigEntity defaultFor(Long userId) {
        UserDndConfigEntity c = new UserDndConfigEntity();
        c.userId = userId;
        c.enabled = true;
        c.startTime = LocalTime.parse("22:00");
        c.endTime = LocalTime.parse("08:00");
        c.updatedAt = LocalDateTime.now();
        return c;
    }

    @PrePersist
    void onCreate() {
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ===== getters / setters =====
    public Long getId() { return id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
