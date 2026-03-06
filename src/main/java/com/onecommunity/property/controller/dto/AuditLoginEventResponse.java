package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditLoginEventResponse {
    private Long id;
    private String traceId;
    private Long userId;
    private String mobile;
    private String loginType;
    private String result;
    private String failureReason;
    private String ipAddress;
    private String userAgent;
    private String deviceFingerprint;
    private String geoCity;
    private Instant createdAt;
}
