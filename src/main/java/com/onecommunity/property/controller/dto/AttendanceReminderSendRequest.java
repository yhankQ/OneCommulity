package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AttendanceReminderSendRequest {
    private LocalDate scheduleDate;
    private Integer beforeMinutes;
}
