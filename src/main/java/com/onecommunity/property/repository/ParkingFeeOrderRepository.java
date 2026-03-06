package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingFeeOrderEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingFeeOrderRepository extends JpaRepository<ParkingFeeOrderEntity, Long> {
    List<ParkingFeeOrderEntity> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    Optional<ParkingFeeOrderEntity> findByIdAndOwnerId(Long id, Long ownerId);

    long deleteByOwnerId(Long ownerId);
}
