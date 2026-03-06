package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.VehicleEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VehicleRepository extends JpaRepository<VehicleEntity, Long>, JpaSpecificationExecutor<VehicleEntity> {
    List<VehicleEntity> findByOwnerIdAndDeletedFalseOrderByCreatedAtDesc(Long ownerId);

    List<VehicleEntity> findByOwnerId(Long ownerId);

    Optional<VehicleEntity> findByIdAndDeletedFalse(Long id);

    Optional<VehicleEntity> findByPlateNoAndDeletedFalse(String plateNo);

    long deleteByOwnerId(Long ownerId);
}
