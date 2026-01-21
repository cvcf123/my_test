package org.backend.billing.message.repository;

import org.backend.billing.message.entity.MessageEntity;
import org.backend.billing.message.entity.MessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, MessageStatus status);
    long countByStatus(MessageStatus status);
    List<MessageEntity> findByStatusOrderByCreatedAtAsc(MessageStatus status);

    List<MessageEntity> findByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(MessageStatus status, LocalDateTime t);
    
    List<MessageEntity> findByUserIdAndStatusOrderByCreatedAtAsc(
            Long userId,
            MessageStatus status
    );
}