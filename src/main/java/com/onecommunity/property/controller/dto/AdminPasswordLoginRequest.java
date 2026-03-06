package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminPasswordLoginRequest {

    @NotBlank
    private String mobile;

    @NotBlank
    private String password;
}
