package org.backend.billing.message.repository;

import org.backend.billing.message.entity.DedupeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DedupeRepository extends JpaRepository<DedupeEntity, Long> {
    boolean existsByClientRequestId(String clientRequestId);
}