package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerWechatBindMobileRequest {

    @NotBlank
    private String wechatOpenId;

    @NotBlank
    private String mobile;

    private String password;

    private String name;
}
