package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditEventResponse {
    private Long id;
    private String traceId;
    private String module;
    private String eventType;
    private String action;
    private Long actorId;
    private String actorName;
    private String actorRole;
    private String targetType;
    private Long targetId;
    private String targetName;
    private String result;
    private String riskLevel;
    private String ipAddress;
    private String userAgent;
    private String requestPath;
    private String requestMethod;
    private String errorCode;
    private String errorMessage;
    private String beforeJson;
    private String afterJson;
    private String extraJson;
    private String integrityHash;
    private Instant createdAt;
}
