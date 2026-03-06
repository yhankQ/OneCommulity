package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ImSessionEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImSessionRepository extends JpaRepository<ImSessionEntity, Long> {

    Optional<ImSessionEntity> findByWorkOrderId(Long workOrderId);
}
