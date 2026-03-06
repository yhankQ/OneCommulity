package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.PerfMinuteAggEntity;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerfMinuteAggRepository extends JpaRepository<PerfMinuteAggEntity, Long> {

    Optional<PerfMinuteAggEntity> findByMetricMinuteAndMetricTypeAndMetricKey(Instant metricMinute, String metricType, String metricKey);
}
