package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderAppealEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderAppealRepository extends JpaRepository<WorkOrderAppealEntity, Long> {

    boolean existsByWorkOrderId(Long workOrderId);

    List<WorkOrderAppealEntity> findByWorkOrderIdIn(Collection<Long> workOrderIds);

    void deleteByWorkOrderId(Long workOrderId);
}
