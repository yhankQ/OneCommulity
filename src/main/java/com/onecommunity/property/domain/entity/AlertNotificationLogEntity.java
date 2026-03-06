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
@Table(name = "alert_notification_log")
public class AlertNotificationLogEntity extends BaseEntity {

    @Column(name = "alert_event_id", nullable = false)
    private Long alertEventId;

    @Column(name = "channel", nullable = false, length = 16)
    private String channel;

    @Column(name = "receiver_id")
    private Long receiverId;

    @Column(name = "receiver_mobile", length = 32)
    private String receiverMobile;

    @Column(name = "provider", length = 32)
    private String provider;

    @Column(name = "provider_request_id", length = 128)
    private String providerRequestId;

    @Column(name = "send_status", nullable = false, length = 16)
    private String sendStatus;

    @Column(name = "error_message", length = 512)
    private String errorMessage;

    @Column(name = "sent_at")
    private Instant sentAt;
}
