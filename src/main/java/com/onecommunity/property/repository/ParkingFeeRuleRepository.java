package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingFeeRuleEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingFeeRuleRepository extends JpaRepository<ParkingFeeRuleEntity, Long> {
    List<ParkingFeeRuleEntity> findByEnabledOrderByCreatedAtDesc(boolean enabled);
}
