package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminRevenueReceiptSaveRequest {
    private Long contractId;
    private Long receivableId;
    private Integer periodYear;
    private Integer periodMonth;
    private Instant receiptDate;
    private BigDecimal amount;
    private String payMethod;
    private String voucherNo;
    private String remark;
}
