package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminRevenueResourcePointSaveRequest {
    private Long id;
    private Long projectId;
    private String pointCode;
    private String pointName;
    private String locationText;
    private String specText;
    private BigDecimal unitPrice;
    private String pricingStrategy;
    private String rentableStatus;
    private String status;
}
