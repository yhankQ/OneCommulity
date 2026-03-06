package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminCreateFeeOrderRequest {
    private Long ownerId;
    private Long vehicleId;
    private String orderType;
    private BigDecimal amount;
    private Instant dueAt;
    private String remark;
}
