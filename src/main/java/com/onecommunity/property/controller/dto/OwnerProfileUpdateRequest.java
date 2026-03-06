package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerProfileUpdateRequest {

    @NotNull
    private Long ownerId;

    private String name;

    private String buildings;
}
