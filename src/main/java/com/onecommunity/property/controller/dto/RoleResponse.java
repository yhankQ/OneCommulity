package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleResponse {

    private Long id;
    private String roleCode;
    private String roleName;
    private String status;
    private String dataScope;
    private String remark;
    private boolean system;
    private Instant createdAt;
    private Instant updatedAt;
}
