package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_vehicle")
public class VehicleEntity extends BaseEntity {

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "plate_no", nullable = false, length = 32)
    private String plateNo;

    @Column(name = "plate_type", nullable = false, length = 16)
    private String plateType = "NORMAL";

    @Column(name = "brand", length = 64)
    private String brand;

    @Column(name = "model", length = 64)
    private String model;

    @Column(name = "color", length = 32)
    private String color;

    @Column(name = "house_no", length = 64)
    private String houseNo;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "PENDING";

    @Column(name = "audit_remark", length = 255)
    private String auditRemark;

    @Column(name = "photo_url", length = 255)
    private String photoUrl;

    @Column(name = "bound_space_id")
    private Long boundSpaceId;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;
}
