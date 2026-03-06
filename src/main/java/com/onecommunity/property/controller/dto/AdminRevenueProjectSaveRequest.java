package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminRevenueProjectSaveRequest {
    private Long id;
    private String projectName;
    private String businessType;
    private String buildingName;
    private String areaName;
    private Long ownerUserId;
    private String status;
    private String remark;
}
