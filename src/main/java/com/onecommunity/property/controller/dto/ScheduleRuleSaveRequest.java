package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleRuleSaveRequest {
    private Integer maxWeeklyMinutes;
    private Integer maxConsecutiveWorkDays;
    private Integer minShiftIntervalMinutes;
    private Boolean allowHolidayAutoSkip;
}
