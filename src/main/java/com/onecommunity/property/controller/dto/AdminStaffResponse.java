package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminStaffResponse {

    private Long id;
    private String uid;
    private String role;
    private String name;
    private String mobile;
    private String status;
    private boolean wechatBound;
    private Instant lastLoginAt;
    private Instant createdAt;
    private String department;
    private String buildings;
}
