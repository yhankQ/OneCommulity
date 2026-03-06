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
@Table(name = "oc_parking_record")
public class ParkingRecordEntity extends BaseEntity {

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "plate_no", nullable = false, length = 32)
    private String plateNo;

    @Column(name = "space_id")
    private Long spaceId;

    @Column(name = "entry_at", nullable = false)
    private Instant entryAt;

    @Column(name = "exit_at")
    private Instant exitAt;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes = 0;

    @Column(name = "fee_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal feeAmount = BigDecimal.ZERO;

    @Column(name = "pay_status", nullable = false, length = 16)
    private String payStatus = "UNPAID";
}
