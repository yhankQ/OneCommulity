package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminParkingSpaceSaveRequest {
    private Long id;
    private String spaceCode;
    private String areaName;
    private String areaBuilding;
    private String areaFloor;
    private String areaZone;
    private String spaceType;
    private String status;
    private String remark;
}
