package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sensitive_word")
public class SensitiveWordEntity extends BaseEntity {

    @Column(name = "word", nullable = false, unique = true, length = 64)
    private String word;

    @Column(name = "level", nullable = false, length = 16)
    private String level;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;
}
