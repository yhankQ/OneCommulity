package com.onecommunity.property.domain.entity;

import com.onecommunity.property.domain.model.NoticeLevel;
import com.onecommunity.property.domain.model.NoticeStatus;
import com.onecommunity.property.domain.model.NoticeType;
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
@Table(name = "notice")
public class NoticeEntity extends BaseEntity {

    @Column(name = "title", nullable = false, length = 128)
    private String title;

    @Column(name = "content_rich", nullable = false, columnDefinition = "TEXT")
    private String contentRich;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 16)
    private NoticeLevel level;

    @Enumerated(EnumType.STRING)
    @Column(name = "notice_type", nullable = false, length = 16)
    private NoticeType noticeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private NoticeStatus status;

    @Column(name = "is_pinned", nullable = false)
    private Boolean pinned;

    @Column(name = "effective_start_at", nullable = false)
    private Instant effectiveStartAt;

    @Column(name = "effective_end_at", nullable = false)
    private Instant effectiveEndAt;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;
}
