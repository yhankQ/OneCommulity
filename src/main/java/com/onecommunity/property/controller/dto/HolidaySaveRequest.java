package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HolidaySaveRequest {
    private LocalDate holidayDate;
    private String holidayName;
    private String holidayType;
    private Boolean enabled;
}
