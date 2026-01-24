package org.backend.domain.message.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.backend.domain.message.entity.Message;
import org.backend.domain.message.entity.MessageAttempt;
import org.backend.domain.message.type.ChannelType;
import org.backend.domain.message.type.MessageStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m FROM Message m
        WHERE m.status in (:statuses)
          AND m.availableAt <= :now
          AND m.retryCount < m.maxRetry
        """)
    List<Message> findPendingMessages(@Param("statuses") List<MessageStatus> statuses,
                                      @Param("now") LocalDateTime now,
                                      Pageable pageable);

    Optional<Message> findByDedupKey(String dedupKey);

    
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, MessageStatus status);
    
    long countByMessage_CorrelationId(String correlationId);

    long countByMessage_Id(Long messageId);
    
    // ✅ 목록(최신 200개)
    List<Message> findTop200ByOrderByCreatedAtDesc();

    // ✅ 필터용(선택)
    List<Message> findTop200ByStatusOrderByCreatedAtDesc(MessageStatus status);
    List<Message> findTop200ByChannelTypeOrderByCreatedAtDesc(ChannelType channelType);
    List<Message> findTop200ByStatusAndChannelTypeOrderByCreatedAtDesc(MessageStatus status, ChannelType channelType);

    
    List<Message> findAllByOrderByCreatedAtAsc();

    List<Message> findByStatusOrderByCreatedAtAsc(MessageStatus status);

    List<Message> findByScheduledAtIsNotNullOrderByScheduledAtAsc();

}
