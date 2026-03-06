package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditLoginEventQueryRequest {
    private Instant from;
    private Instant to;
    private Long userId;
    private String mobile;
    private String loginType;
    private String result;
    private String ipAddress;
    private int page = 0;
    private int size = 20;
}
