package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_vehicle_blacklist")
public class VehicleBlacklistEntity extends BaseEntity {

    @Column(name = "plate_no", nullable = false, length = 32)
    private String plateNo;

    @Column(name = "reason_text", length = 255)
    private String reasonText;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;
}
