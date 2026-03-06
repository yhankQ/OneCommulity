package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StaffOperationLogResponse {

    private Long id;
    private Long staffId;
    private String staffName;
    private Long operatorId;
    private String operatorName;
    private String operationType;
    private String operationDetail;
    private String ipAddress;
    private String userAgent;
    private Instant createdAt;
}
