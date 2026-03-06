package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminHandleVehicleAlertRequest {
    private Long handlerId;
    private String status;
    private String detailText;
}
