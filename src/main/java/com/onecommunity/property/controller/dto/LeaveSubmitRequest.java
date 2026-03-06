package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeaveSubmitRequest {
    private Long staffId;
    private String leaveType;
    private Instant startAt;
    private Instant endAt;
    private String reasonText;
}
