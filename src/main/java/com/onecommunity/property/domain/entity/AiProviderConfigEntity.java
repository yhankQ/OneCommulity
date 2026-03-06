package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_ai_provider_config")
public class AiProviderConfigEntity extends BaseEntity {

    @Column(name = "provider_code", nullable = false, unique = true, length = 32)
    private String providerCode;

    @Column(name = "base_url", nullable = false, length = 255)
    private String baseUrl;

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName;

    @Column(name = "api_key", nullable = false, length = 512)
    private String apiKey;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "is_active", nullable = false)
    private boolean active = false;

    @Column(name = "remark", length = 255)
    private String remark;
}
