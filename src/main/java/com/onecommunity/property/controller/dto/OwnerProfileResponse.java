package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerProfileResponse {

    private Long userId;
    private String name;
    private String mobile;
    private String building;
    private String buildings;
}
