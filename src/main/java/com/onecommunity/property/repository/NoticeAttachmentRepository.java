package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.NoticeAttachmentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeAttachmentRepository extends JpaRepository<NoticeAttachmentEntity, Long> {
    List<NoticeAttachmentEntity> findByNoticeIdOrderBySortNoAscCreatedAtAsc(Long noticeId);

    void deleteByNoticeId(Long noticeId);
}
