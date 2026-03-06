package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingReservationEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ParkingReservationRepository extends JpaRepository<ParkingReservationEntity, Long>, JpaSpecificationExecutor<ParkingReservationEntity> {
    List<ParkingReservationEntity> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    long deleteByOwnerId(Long ownerId);

    boolean existsBySpaceIdAndStatusInAndReserveStartAtLessThanEqualAndReserveEndAtGreaterThanEqual(
        Long spaceId, List<String> statuses, Instant end, Instant start);
}
