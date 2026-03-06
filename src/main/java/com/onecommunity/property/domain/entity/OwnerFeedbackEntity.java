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
@Table(name = "owner_feedback")
public class OwnerFeedbackEntity extends BaseEntity {

    @Column(name = "feedback_no", nullable = false, unique = true, length = 64)
    private String feedbackNo;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "type_code", nullable = false, length = 16)
    private String typeCode;

    @Column(name = "sub_type_code", length = 32)
    private String subTypeCode;

    @Column(name = "title", nullable = false, length = 128)
    private String title;

    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "location_text", length = 128)
    private String locationText;

    @Column(name = "anonymous_flag", nullable = false)
    private boolean anonymousFlag;

    @Column(name = "confidential_flag", nullable = false)
    private boolean confidentialFlag;

    @Column(name = "media_json", columnDefinition = "json")
    private String mediaJson;

    @Column(name = "expected_time_code", length = 16)
    private String expectedTimeCode;

    @Column(name = "urgency_code", nullable = false, length = 16)
    private String urgencyCode;

    @Column(name = "status_code", nullable = false, length = 16)
    private String statusCode;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "assignee_name", length = 64)
    private String assigneeName;

    @Column(name = "urge_count", nullable = false)
    private Integer urgeCount = 0;

    @Column(name = "last_urge_at")
    private Instant lastUrgeAt;

    @Column(name = "reply_text", columnDefinition = "TEXT")
    private String replyText;

    @Column(name = "reply_private_flag", nullable = false)
    private boolean replyPrivateFlag;

    @Column(name = "reject_reason", length = 255)
    private String rejectReason;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "closed_by")
    private Long closedBy;

    @Column(name = "evaluate_star")
    private Integer evaluateStar;

    @Column(name = "evaluate_text", length = 255)
    private String evaluateText;

    @Column(name = "evaluated_at")
    private Instant evaluatedAt;

    @Column(name = "work_order_id")
    private Long workOrderId;
}

