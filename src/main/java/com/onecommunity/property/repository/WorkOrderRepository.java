package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WorkOrderRepository extends JpaRepository<WorkOrderEntity, Long>, JpaSpecificationExecutor<WorkOrderEntity> {

    Optional<WorkOrderEntity> findByCode(String code);

    List<WorkOrderEntity> findByOwnerId(Long ownerId);

    List<WorkOrderEntity> findByStatusAndCompletedAtBefore(WorkOrderStatus status, Instant threshold);

    List<WorkOrderEntity> findByStatusAndCreatedAtBefore(WorkOrderStatus status, Instant threshold);
}
