package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ImMessageReadEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImMessageReadRepository extends JpaRepository<ImMessageReadEntity, Long> {

    boolean existsByMessageIdAndUserId(Long messageId, Long userId);

    @Query("SELECT COUNT(m) FROM ImMessageEntity m WHERE m.sessionId = :sessionId AND m.senderId <> :userId " +
        "AND NOT EXISTS (SELECT 1 FROM ImMessageReadEntity r WHERE r.messageId = m.id AND r.userId = :userId)")
    long countUnreadBySessionIdAndUserId(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    @Query("SELECT m.id FROM ImMessageEntity m WHERE m.sessionId = :sessionId AND m.senderId <> :userId " +
        "AND NOT EXISTS (SELECT 1 FROM ImMessageReadEntity r WHERE r.messageId = m.id AND r.userId = :userId)")
    List<Long> findUnreadMessageIds(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    void deleteBySessionId(Long sessionId);
}
