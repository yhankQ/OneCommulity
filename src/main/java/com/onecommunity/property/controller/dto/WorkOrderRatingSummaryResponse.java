package com.onecommunity.property.controller.dto;

import lombok.Data;

@Data
public class WorkOrderRatingSummaryResponse {

    private Long evaluationCount;
    private Long positiveCount;
    private Double positiveRate;
    private Double averageStar;
}
