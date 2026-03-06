package com.onecommunity.property.application.service.audit;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditWriteRequest {
    private String module;
    private String eventType;
    private String action;
    private Long actorId;
    private String actorName;
    private String actorRole;
    private String targetType;
    private Long targetId;
    private String targetName;
    private String result = "SUCCESS";
    private String riskLevel = "LOW";
    private String errorCode;
    private String errorMessage;
    private String beforeJson;
    private String afterJson;
    private String extraJson;
}
