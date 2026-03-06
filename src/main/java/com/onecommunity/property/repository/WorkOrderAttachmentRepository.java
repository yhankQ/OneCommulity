package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderAttachmentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderAttachmentRepository extends JpaRepository<WorkOrderAttachmentEntity, Long> {

    List<WorkOrderAttachmentEntity> findByIdIn(List<Long> ids);

    List<WorkOrderAttachmentEntity> findByWorkOrderIdOrderByIdAsc(Long workOrderId);

    void deleteByWorkOrderId(Long workOrderId);
}
