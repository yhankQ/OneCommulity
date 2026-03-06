package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AlertEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AlertEventRepository extends JpaRepository<AlertEventEntity, Long>, JpaSpecificationExecutor<AlertEventEntity> {

    void deleteByWorkOrderId(Long workOrderId);
}
