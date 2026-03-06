package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminLoginResponse {

    private Long userId;
    private String role;
    private String name;
    private String mobile;
    private String token;
    private String refreshToken;
    private Long expiresIn;
    private boolean wechatBound;
    private boolean bindRequired;
    private String wechatOpenId;
}
