package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerLoginResponse {

    private Long userId;
    private String name;
    private String mobile;
    private String building;
    private String token;
    private String refreshToken;
    private Long expiresIn;
    private boolean bindRequired;
    private String wechatOpenId;
    private boolean blacklisted;
}
