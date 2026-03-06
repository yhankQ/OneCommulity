package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.MessageReminderEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MessageReminderRepository extends JpaRepository<MessageReminderEntity, Long>,
    JpaSpecificationExecutor<MessageReminderEntity> {
    Page<MessageReminderEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<MessageReminderEntity> findByUserIdAndReadFlagOrderByCreatedAtDesc(Long userId, boolean readFlag, Pageable pageable);

    long countByUserIdAndReadFlag(Long userId, boolean readFlag);

    List<MessageReminderEntity> findByIdInAndUserId(List<Long> ids, Long userId);

    boolean existsByUserIdAndRemindTypeAndRefTypeAndRefIdAndCreatedAtAfter(
        Long userId, String remindType, String refType, Long refId, java.time.Instant createdAfter);

    long deleteByCreatedAtBefore(java.time.Instant createdAt);

    long deleteByUserId(Long userId);

    List<MessageReminderEntity> findByCreatedAtBetween(Instant from, Instant to);
}
