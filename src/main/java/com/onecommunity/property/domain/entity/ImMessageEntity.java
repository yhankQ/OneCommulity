package com.onecommunity.property.domain.entity;

import com.onecommunity.property.domain.model.ImMessageType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "im_message")
public class ImMessageEntity extends BaseEntity {

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "msg_type", nullable = false, length = 16)
    private ImMessageType msgType;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "filtered_content", columnDefinition = "TEXT")
    private String filteredContent;

    @Column(name = "is_blocked", nullable = false)
    private Boolean blocked;
}
