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
@Table(name = "oc_parking_fee_order")
public class ParkingFeeOrderEntity extends BaseEntity {

    @Column(name = "order_no", nullable = false, length = 64)
    private String orderNo;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "order_type", nullable = false, length = 16)
    private String orderType = "TEMP";

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "UNPAID";

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "remark", length = 255)
    private String remark;
}
