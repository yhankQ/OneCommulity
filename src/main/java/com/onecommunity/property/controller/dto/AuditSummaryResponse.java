package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditSummaryResponse {
    private long totalEvents;
    private long failedLoginCount;
    private long highRiskCount;
    private long todayHighRiskCount;
}
