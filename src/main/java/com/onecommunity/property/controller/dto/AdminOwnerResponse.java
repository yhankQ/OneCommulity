package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminOwnerResponse {

    private Long id;
    private String uid;
    private String name;
    private String mobile;
    private String status;
    private String buildings;
    private boolean wechatBound;
    private boolean blacklisted;
    private boolean favorite;
    private String adminRemark;
    private Instant lastLoginAt;
    private Instant createdAt;
}
