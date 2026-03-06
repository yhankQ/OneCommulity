package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_revenue_project")
public class RevenueProjectEntity extends BaseEntity {

    @Column(name = "project_name", nullable = false, length = 128)
    private String projectName;

    @Column(name = "business_type", nullable = false, length = 16)
    private String businessType;

    @Column(name = "building_name", length = 64)
    private String buildingName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "owner_user_id")
    private Long ownerUserId;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ENABLED";

    @Column(name = "remark", length = 255)
    private String remark;
}
