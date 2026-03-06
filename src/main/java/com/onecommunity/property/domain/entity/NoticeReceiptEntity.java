package com.onecommunity.property.domain.entity;

import com.onecommunity.property.domain.model.NoticeReceiptType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notice_receipt")
public class NoticeReceiptEntity extends BaseEntity {

    @Column(name = "notice_id", nullable = false)
    private Long noticeId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "receipt_type", nullable = false, length = 8)
    private NoticeReceiptType receiptType;

    @Column(name = "ack_at")
    private Instant ackAt;

    @Column(name = "client_ip", length = 64)
    private String clientIp;

    @Column(name = "user_agent", length = 256)
    private String userAgent;
}
