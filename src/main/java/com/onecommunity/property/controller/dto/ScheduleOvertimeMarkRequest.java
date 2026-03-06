package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleOvertimeMarkRequest {
    private Integer overtimeMinutes;
    private Long operatorId;
    private String noteText;
}
