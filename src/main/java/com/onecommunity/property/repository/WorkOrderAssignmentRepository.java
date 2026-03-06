package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderAssignmentEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderAssignmentRepository extends JpaRepository<WorkOrderAssignmentEntity, Long> {

    List<WorkOrderAssignmentEntity> findByWorkOrderIdIn(Collection<Long> workOrderIds);

    void deleteByWorkOrderId(Long workOrderId);
}
