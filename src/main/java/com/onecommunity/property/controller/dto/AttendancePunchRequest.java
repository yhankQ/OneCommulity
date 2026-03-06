package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AttendancePunchRequest {
    private Long staffId;
    private LocalDate attendanceDate;
    private String type;
    private String location;
}
