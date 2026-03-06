package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminParkingDiscountSaveRequest {
    private Long id;
    private String campaignName;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal minAmount;
    private Instant startAt;
    private Instant endAt;
    private Boolean enabled;
    private String remark;
}
