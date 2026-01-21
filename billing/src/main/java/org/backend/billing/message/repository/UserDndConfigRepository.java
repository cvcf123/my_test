package org.backend.billing.message.repository;

import java.util.Optional;

import org.backend.billing.message.entity.UserDndConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserDndConfigRepository extends JpaRepository<UserDndConfigEntity, Long> {
    Optional<UserDndConfigEntity> findByUserId(Long userId);
}