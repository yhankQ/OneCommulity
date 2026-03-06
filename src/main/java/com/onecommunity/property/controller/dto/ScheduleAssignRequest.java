package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleAssignRequest {
    private Long staffId;
    private List<Long> staffIds;
    private LocalDate scheduleDate;
    private Long shiftId;
    private Long operatorId;
    private String noteText;
}
