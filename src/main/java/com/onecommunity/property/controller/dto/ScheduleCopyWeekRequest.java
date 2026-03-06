package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleCopyWeekRequest {
    private LocalDate fromWeekStart;
    private LocalDate toWeekStart;
    private Long operatorId;
}
