package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SwapRequestCreateRequest {
    private Long fromStaffId;
    private Long toStaffId;
    private Long fromScheduleId;
    private Long toScheduleId;
    private String reasonText;
}
