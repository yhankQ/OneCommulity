package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminStaffUpdateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String mobile;

    @NotBlank
    private String role;

    private String department;

    private String buildings;
}
