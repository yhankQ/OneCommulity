package com.onecommunity.property.controller.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminParkingFeeRuleSaveRequest {
    private Long id;
    private String ruleName;
    private String ruleType;
    private BigDecimal priceAmount;
    private String unitText;
    private Boolean enabled;
    private String remark;
}
