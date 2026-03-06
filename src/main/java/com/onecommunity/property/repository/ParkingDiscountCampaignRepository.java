package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ParkingDiscountCampaignEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingDiscountCampaignRepository extends JpaRepository<ParkingDiscountCampaignEntity, Long> {
    List<ParkingDiscountCampaignEntity> findByEnabledAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
        boolean enabled, Instant startAt, Instant endAt);
}
