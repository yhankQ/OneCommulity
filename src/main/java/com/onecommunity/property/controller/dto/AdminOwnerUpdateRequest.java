package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminOwnerUpdateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String mobile;

    private String status;

    private String buildings;

    private String password;
}

