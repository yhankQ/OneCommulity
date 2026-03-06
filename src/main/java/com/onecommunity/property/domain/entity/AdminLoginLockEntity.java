package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_admin_login_lock")
public class AdminLoginLockEntity extends BaseEntity {

    @Column(name = "mobile", nullable = false, length = 20)
    private String mobile;

    @Column(name = "role_code", length = 32)
    private String roleCode;

    @Column(name = "fail_count", nullable = false)
    private int failCount = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_fail_at")
    private Instant lastFailAt;

    @Column(name = "last_fail_ip", length = 64)
    private String lastFailIp;

    @Column(name = "last_success_at")
    private Instant lastSuccessAt;

    @Column(name = "last_success_ip", length = 64)
    private String lastSuccessIp;

    @Column(name = "last_success_city", length = 64)
    private String lastSuccessCity;
}
