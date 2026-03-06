package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notice_target")
public class NoticeTargetEntity extends BaseEntity {

    @Column(name = "notice_id", nullable = false)
    private Long noticeId;

    @Column(name = "target_type", nullable = false, length = 16)
    private String targetType;

    @Column(name = "target_value", nullable = false, length = 64)
    private String targetValue;
}
