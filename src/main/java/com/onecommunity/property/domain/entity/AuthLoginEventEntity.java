package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "auth_login_event")
public class AuthLoginEventEntity extends BaseEntity {

    @Column(name = "trace_id", nullable = false, length = 64)
    private String traceId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "mobile", length = 20)
    private String mobile;

    @Column(name = "login_type", nullable = false, length = 16)
    private String loginType;

    @Column(name = "result", nullable = false, length = 16)
    private String result;

    @Column(name = "failure_reason", length = 64)
    private String failureReason;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "device_fingerprint", length = 128)
    private String deviceFingerprint;

    @Column(name = "geo_city", length = 64)
    private String geoCity;
}
