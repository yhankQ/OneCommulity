package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.SupervisionTaskEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupervisionTaskRepository extends JpaRepository<SupervisionTaskEntity, Long> {

    Optional<SupervisionTaskEntity> findFirstBySourceWorkOrderIdOrderByCreatedAtDesc(Long sourceWorkOrderId);

    List<SupervisionTaskEntity> findByStatusOrderByDueAtAsc(String status);

    void deleteBySourceWorkOrderId(Long sourceWorkOrderId);
}
