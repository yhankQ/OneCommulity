package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderProcessLogEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderProcessLogRepository extends JpaRepository<WorkOrderProcessLogEntity, Long> {

    List<WorkOrderProcessLogEntity> findByWorkOrderIdOrderByCreatedAtAsc(Long workOrderId);

    List<WorkOrderProcessLogEntity> findByWorkOrderIdInOrderByWorkOrderIdAscCreatedAtAsc(Collection<Long> workOrderIds);

    void deleteByWorkOrderId(Long workOrderId);
}
