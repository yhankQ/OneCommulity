package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminRevenueContractSaveRequest {
    private Long id;
    private String contractNo;
    private String partyName;
    private String businessType;
    private Long projectId;
    private Long resourcePointId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String billingCycle;
    private String amountRule;
    private BigDecimal amountValue;
    private String remark;
}
