package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "owner_feedback_type_config")
public class OwnerFeedbackTypeConfigEntity extends BaseEntity {

    @Column(name = "type_code", nullable = false, length = 16)
    private String typeCode;

    @Column(name = "sub_type_code", nullable = false, length = 32)
    private String subTypeCode;

    @Column(name = "sub_type_name", nullable = false, length = 64)
    private String subTypeName;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo = 100;
}

