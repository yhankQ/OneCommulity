package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleLockRequest {
    private LocalDate lockBeforeDate;
    private String reason;
    private Long operatorId;
}
