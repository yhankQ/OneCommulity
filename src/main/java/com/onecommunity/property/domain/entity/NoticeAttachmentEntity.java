package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notice_attachment")
public class NoticeAttachmentEntity extends BaseEntity {

    @Column(name = "notice_id", nullable = false)
    private Long noticeId;

    @Column(name = "media_type", nullable = false, length = 16)
    private String mediaType;

    @Column(name = "file_name", nullable = false, length = 256)
    private String fileName;

    @Column(name = "file_url", nullable = false, length = 512)
    private String fileUrl;

    @Column(name = "file_size", nullable = false)
    private Long fileSize = 0L;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo = 0;

    @Column(name = "uploaded_by", nullable = false)
    private Long uploadedBy;
}
