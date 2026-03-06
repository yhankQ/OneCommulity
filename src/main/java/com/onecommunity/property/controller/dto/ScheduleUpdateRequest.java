package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleUpdateRequest {
    private Long staffId;
    private LocalDate scheduleDate;
    private Long shiftId;
    private String noteText;
    private Long operatorId;
}
