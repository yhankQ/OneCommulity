package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerVehicleUpdateRequest {
    private Long ownerId;
    private String brand;
    private String model;
    private String color;
    private String houseNo;
    private String photoUrl;
}
