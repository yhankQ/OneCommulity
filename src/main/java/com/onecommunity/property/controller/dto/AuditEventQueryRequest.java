package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditEventQueryRequest {
    private Instant from;
    private Instant to;
    private String module;
    private String eventType;
    private String action;
    private String result;
    private String riskLevel;
    private Long actorId;
    private String targetType;
    private Long targetId;
    private String keyword;
    private String traceId;
    private int page = 0;
    private int size = 20;
}
