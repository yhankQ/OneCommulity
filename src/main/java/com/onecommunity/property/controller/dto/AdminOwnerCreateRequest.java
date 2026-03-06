package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminOwnerCreateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String mobile;

    @NotBlank
    private String password;

    private String status;

    private String buildings;

    private Boolean blacklisted;

    private Boolean favorite;

    private String adminRemark;
}

