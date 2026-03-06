package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingRecordEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingRecordRepository extends JpaRepository<ParkingRecordEntity, Long> {
    List<ParkingRecordEntity> findByOwnerIdOrderByEntryAtDesc(Long ownerId);

    List<ParkingRecordEntity> findByPlateNoOrderByEntryAtDesc(String plateNo);

    long deleteByOwnerId(Long ownerId);
}
