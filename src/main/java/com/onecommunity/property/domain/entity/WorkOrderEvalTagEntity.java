package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "work_order_eval_tag")
public class WorkOrderEvalTagEntity extends BaseEntity {

    @Column(name = "tag_code", nullable = false, unique = true, length = 64)
    private String tagCode;

    @Column(name = "tag_name", nullable = false, length = 64)
    private String tagName;

    @Column(name = "sentiment", nullable = false, length = 16)
    private String sentiment;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo = 0;
}
