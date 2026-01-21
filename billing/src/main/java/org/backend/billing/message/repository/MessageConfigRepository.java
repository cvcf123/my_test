package org.backend.billing.message.repository;

import org.backend.billing.message.entity.MessageConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageConfigRepository extends JpaRepository<MessageConfigEntity, Long> {
}