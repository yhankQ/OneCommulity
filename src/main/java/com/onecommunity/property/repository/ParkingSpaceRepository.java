package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingSpaceEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ParkingSpaceRepository extends JpaRepository<ParkingSpaceEntity, Long>, JpaSpecificationExecutor<ParkingSpaceEntity> {
    Optional<ParkingSpaceEntity> findBySpaceCode(String spaceCode);

    long countByStatus(String status);

    List<ParkingSpaceEntity> findByOwnerId(Long ownerId);
}
