package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleCreateRequest {

    @NotBlank
    private String roleCode;

    @NotBlank
    private String roleName;

    private String status;

    private String dataScope;

    private String remark;
}
