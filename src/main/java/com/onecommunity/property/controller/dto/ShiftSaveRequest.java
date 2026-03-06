package com.onecommunity.property.controller.dto;

import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShiftSaveRequest {
    private String shiftCode;
    private String shiftName;
    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean restDay;
    private Boolean enabled;
    private Integer sortNo;
}
