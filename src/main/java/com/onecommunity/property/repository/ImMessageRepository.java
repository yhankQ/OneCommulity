package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ImMessageEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImMessageRepository extends JpaRepository<ImMessageEntity, Long> {

    List<ImMessageEntity> findBySessionIdOrderByCreatedAtAsc(Long sessionId);

    void deleteBySessionId(Long sessionId);
}
