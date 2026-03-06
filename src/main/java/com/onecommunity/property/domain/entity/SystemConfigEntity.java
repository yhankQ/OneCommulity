package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_system_config")
public class SystemConfigEntity extends BaseEntity {

    @Column(name = "config_key", nullable = false, unique = true, length = 128)
    private String configKey;

    @Column(name = "config_group", nullable = false, length = 64)
    private String configGroup;

    @Column(name = "value_type", nullable = false, length = 16)
    private String valueType = "STRING";

    @Column(name = "value_json", columnDefinition = "LONGTEXT")
    private String valueJson;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "version_no", nullable = false)
    private long versionNo = 1L;

    @Column(name = "remark", length = 255)
    private String remark;
}
