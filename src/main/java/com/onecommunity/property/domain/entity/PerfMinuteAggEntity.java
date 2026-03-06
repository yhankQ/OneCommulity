package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_perf_minute_agg")
public class PerfMinuteAggEntity extends BaseEntity {

    @Column(name = "metric_minute", nullable = false)
    private Instant metricMinute;

    @Column(name = "metric_type", nullable = false, length = 16)
    private String metricType;

    @Column(name = "metric_key", nullable = false, length = 128)
    private String metricKey;

    @Column(name = "total_count", nullable = false)
    private long totalCount = 0L;

    @Column(name = "fail_count", nullable = false)
    private long failCount = 0L;

    @Column(name = "slow_count", nullable = false)
    private long slowCount = 0L;

    @Column(name = "avg_cost_ms", nullable = false, precision = 12, scale = 2)
    private BigDecimal avgCostMs = BigDecimal.ZERO;

    @Column(name = "max_cost_ms", nullable = false)
    private long maxCostMs = 0L;
}
