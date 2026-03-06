package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_admin_security_policy")
public class AdminSecurityPolicyEntity extends BaseEntity {

    @Column(name = "role_code", nullable = false, unique = true, length = 32)
    private String roleCode;

    @Column(name = "whitelist_enabled", nullable = false)
    private boolean whitelistEnabled = false;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "remark", length = 255)
    private String remark;
}
