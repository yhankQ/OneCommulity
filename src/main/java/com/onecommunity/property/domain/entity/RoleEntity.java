package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_role")
public class RoleEntity extends BaseEntity {

    @Column(name = "role_code", nullable = false, unique = true, length = 32)
    private String roleCode;

    @Column(name = "role_name", nullable = false, unique = true, length = 64)
    private String roleName;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ENABLED";

    @Column(name = "data_scope", length = 32)
    private String dataScope;

    @Column(name = "remark", length = 256)
    private String remark;

    @Column(name = "is_system", nullable = false)
    private boolean system = false;

    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;
}
