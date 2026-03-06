package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.VehicleBlacklistEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleBlacklistRepository extends JpaRepository<VehicleBlacklistEntity, Long> {
    Optional<VehicleBlacklistEntity> findByPlateNoAndEnabled(String plateNo, boolean enabled);
}
