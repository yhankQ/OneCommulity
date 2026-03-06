package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "owner_feedback_progress")
public class OwnerFeedbackProgressEntity extends BaseEntity {

    @Column(name = "feedback_id", nullable = false)
    private Long feedbackId;

    @Column(name = "action_type", nullable = false, length = 32)
    private String actionType;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "operator_name", length = 64)
    private String operatorName;

    @Column(name = "content_text", columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "attachment_json", columnDefinition = "json")
    private String attachmentJson;
}

