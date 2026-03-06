package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.NoticeTargetEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeTargetRepository extends JpaRepository<NoticeTargetEntity, Long> {
    void deleteByNoticeId(Long noticeId);

    List<NoticeTargetEntity> findByNoticeId(Long noticeId);

    List<NoticeTargetEntity> findByNoticeIdIn(Collection<Long> noticeIds);
}
