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
@Table(name = "oc_parking_space")
public class ParkingSpaceEntity extends BaseEntity {

    @Column(name = "space_code", nullable = false, length = 64)
    private String spaceCode;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "area_building", length = 64)
    private String areaBuilding;

    @Column(name = "area_floor", length = 32)
    private String areaFloor;

    @Column(name = "area_zone", length = 64)
    private String areaZone;

    @Column(name = "space_type", nullable = false, length = 16)
    private String spaceType = "FIXED";

    @Column(name = "status", nullable = false, length = 16)
    private String status = "VACANT";

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "current_vehicle_id")
    private Long currentVehicleId;

    @Column(name = "expire_at")
    private Instant expireAt;

    @Column(name = "remark", length = 255)
    private String remark;
}
