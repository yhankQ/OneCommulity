package com.onecommunity.property.application.service.audit;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginEventWriteRequest {
    private Long userId;
    private String mobile;
    private String loginType;
    private String result;
    private String failureReason;
    private String deviceFingerprint;
    private String geoCity;
}
