package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditRiskAlertResponse {
    private Long id;
    private String ruleCode;
    private String riskLevel;
    private Long auditEventId;
    private String status;
    private Long handlerId;
    private Instant resolvedAt;
    private String note;
    private Instant createdAt;
}
