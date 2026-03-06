package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_revenue_resource_point")
public class RevenueResourcePointEntity extends BaseEntity {

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "point_code", nullable = false, length = 64)
    private String pointCode;

    @Column(name = "point_name", length = 128)
    private String pointName;

    @Column(name = "location_text", length = 255)
    private String locationText;

    @Column(name = "spec_text", length = 255)
    private String specText;

    @Column(name = "unit_price", precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "pricing_strategy", length = 255)
    private String pricingStrategy;

    @Column(name = "rentable_status", nullable = false, length = 16)
    private String rentableStatus = "AVAILABLE";

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ENABLED";
}
