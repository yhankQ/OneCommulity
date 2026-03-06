package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.NoticeOperationLogEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeOperationLogRepository extends JpaRepository<NoticeOperationLogEntity, Long> {
    List<NoticeOperationLogEntity> findByNoticeIdOrderByCreatedAtDesc(Long noticeId);
}
