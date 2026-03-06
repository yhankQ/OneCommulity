package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminStaffCreateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String mobile;

    @NotBlank
    private String role;

    @NotBlank
    private String password;

    private String wechatOpenId;

    private String department;

    private String buildings;
}
