package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "owner_feedback_reply_template")
public class OwnerFeedbackReplyTemplateEntity extends BaseEntity {

    @Column(name = "template_name", nullable = false, length = 64)
    private String templateName;

    @Column(name = "template_text", nullable = false, length = 255)
    private String templateText;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo = 100;
}

