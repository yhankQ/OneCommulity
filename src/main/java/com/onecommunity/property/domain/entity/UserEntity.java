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
@Table(name = "oc_user")
public class UserEntity extends BaseEntity {

    @Column(name = "uid", nullable = false, unique = true, length = 64)
    private String uid;

    @Column(name = "role", nullable = false, length = 32)
    private String role;

    @Column(name = "name", nullable = false, length = 64)
    private String name;

    @Column(name = "mobile", nullable = false, length = 32)
    private String mobile;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "password_hash", length = 128)
    private String passwordHash;

    @Column(name = "wechat_open_id", unique = true, length = 128)
    private String wechatOpenId;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "department", length = 64)
    private String department;

    @Column(name = "buildings", length = 256)
    private String buildings;

    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;

    @Column(name = "is_blacklisted", nullable = false)
    private boolean blacklisted = false;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite = false;

    @Column(name = "admin_remark", length = 256)
    private String adminRemark;
}
