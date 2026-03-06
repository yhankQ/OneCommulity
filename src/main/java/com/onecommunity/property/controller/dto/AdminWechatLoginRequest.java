package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminWechatLoginRequest {

    @NotBlank
    private String wechatOpenId;

    private String mobile;

    private String password;
}
