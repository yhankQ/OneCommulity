package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AttendanceUpdateRequest {
    private Instant checkInAt;
    private Instant checkOutAt;
    private String checkInLocation;
    private String checkOutLocation;
    private String status;
    private String abnormalReason;
    private Integer overtimeMinutes;
}
