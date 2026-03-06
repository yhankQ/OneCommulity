package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_admin_ip_whitelist")
public class AdminIpWhitelistEntity extends BaseEntity {

    @Column(name = "role_code", nullable = false, length = 32)
    private String roleCode;

    @Column(name = "ip_pattern", nullable = false, length = 64)
    private String ipPattern;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "remark", length = 255)
    private String remark;
}
