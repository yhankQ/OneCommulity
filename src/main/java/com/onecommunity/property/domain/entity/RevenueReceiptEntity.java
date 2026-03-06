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
@Table(name = "oc_revenue_receipt")
public class RevenueReceiptEntity extends BaseEntity {

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "business_type", nullable = false, length = 16)
    private String businessType;

    @Column(name = "receivable_id")
    private Long receivableId;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    @Column(name = "period_month", nullable = false)
    private int periodMonth;

    @Column(name = "receipt_date", nullable = false)
    private Instant receiptDate;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "pay_method", length = 32)
    private String payMethod;

    @Column(name = "voucher_no", length = 64)
    private String voucherNo;

    @Column(name = "remark", length = 255)
    private String remark;
}
