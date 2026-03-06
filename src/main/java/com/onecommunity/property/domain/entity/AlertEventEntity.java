package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "alert_event")
public class AlertEventEntity extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;

    @Column(name = "alert_type", nullable = false, length = 32)
    private String alertType;

    @Column(name = "threshold_minutes", nullable = false)
    private Integer thresholdMinutes;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status;
}
