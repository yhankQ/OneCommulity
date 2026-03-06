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
@Table(name = "oc_vehicle_alert")
public class VehicleAlertEntity extends BaseEntity {

    @Column(name = "alert_type", nullable = false, length = 32)
    private String alertType;

    @Column(name = "plate_no", nullable = false, length = 32)
    private String plateNo;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "space_id")
    private Long spaceId;

    @Column(name = "alert_level", nullable = false, length = 16)
    private String alertLevel = "MEDIUM";

    @Column(name = "status", nullable = false, length = 16)
    private String status = "OPEN";

    @Column(name = "detail_text", length = 512)
    private String detailText;

    @Column(name = "handled_by")
    private Long handledBy;

    @Column(name = "handled_at")
    private Instant handledAt;
}
