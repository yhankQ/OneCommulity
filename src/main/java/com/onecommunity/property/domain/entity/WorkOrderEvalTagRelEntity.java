package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "work_order_eval_tag_rel")
public class WorkOrderEvalTagRelEntity extends BaseEntity {

    @Column(name = "evaluation_id", nullable = false)
    private Long evaluationId;

    @Column(name = "tag_id", nullable = false)
    private Long tagId;
}
