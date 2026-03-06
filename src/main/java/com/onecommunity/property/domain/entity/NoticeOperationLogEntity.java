package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notice_operation_log")
public class NoticeOperationLogEntity extends BaseEntity {

    @Column(name = "notice_id", nullable = false)
    private Long noticeId;

    @Column(name = "operator_id", nullable = false)
    private Long operatorId;

    @Column(name = "action_type", nullable = false, length = 32)
    private String actionType;

    @Column(name = "detail_text", length = 512)
    private String detailText;
}
