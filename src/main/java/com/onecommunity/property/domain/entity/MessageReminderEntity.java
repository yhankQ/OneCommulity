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
@Table(name = "oc_message_reminder")
public class MessageReminderEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "remind_type", nullable = false, length = 32)
    private String remindType;

    @Column(name = "title", nullable = false, length = 128)
    private String title;

    @Column(name = "content_text", nullable = false, length = 512)
    private String contentText;

    @Column(name = "ref_type", length = 32)
    private String refType;

    @Column(name = "ref_id")
    private Long refId;

    @Column(name = "read_flag", nullable = false)
    private boolean readFlag = false;

    @Column(name = "read_at")
    private Instant readAt;
}
