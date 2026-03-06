package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackProcessConfigSaveRequest {

    private String typeCode;
    private Integer limitHours;
    private Integer urgeMaxCount;
    private Boolean overtimeAutoRemind;
    private Boolean overtimeAutoEscalate;
}
