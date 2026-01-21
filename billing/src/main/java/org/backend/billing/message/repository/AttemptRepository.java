package org.backend.billing.message.repository;

import org.backend.billing.message.entity.AttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttemptRepository extends JpaRepository<AttemptEntity, Long> {
    List<AttemptEntity> findAllByOrderByCreatedAtAsc();
    List<AttemptEntity> findByMessageIdOrderByAttemptNoAsc(Long messageId);
}