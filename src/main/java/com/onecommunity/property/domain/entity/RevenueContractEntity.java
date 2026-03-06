package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_revenue_contract")
public class RevenueContractEntity extends BaseEntity {

    @Column(name = "contract_no", nullable = false, length = 64)
    private String contractNo;

    @Column(name = "party_name", nullable = false, length = 128)
    private String partyName;

    @Column(name = "business_type", nullable = false, length = 16)
    private String businessType;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "resource_point_id")
    private Long resourcePointId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "billing_cycle", nullable = false, length = 16)
    private String billingCycle = "MONTH";

    @Column(name = "amount_rule", nullable = false, length = 16)
    private String amountRule = "FIXED";

    @Column(name = "amount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountValue;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "DRAFT";

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "terminated_at")
    private Instant terminatedAt;

    @Column(name = "remark", length = 255)
    private String remark;
}
