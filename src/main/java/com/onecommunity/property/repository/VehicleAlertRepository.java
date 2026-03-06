package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.VehicleAlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VehicleAlertRepository extends JpaRepository<VehicleAlertEntity, Long>, JpaSpecificationExecutor<VehicleAlertEntity> {
    long countByStatus(String status);

    long deleteByOwnerId(Long ownerId);
}
