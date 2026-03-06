package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.NoticeEntity;
import com.onecommunity.property.domain.model.NoticeStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface NoticeRepository extends JpaRepository<NoticeEntity, Long>, JpaSpecificationExecutor<NoticeEntity> {
    List<NoticeEntity> findByStatusOrderByPinnedDescCreatedAtDesc(NoticeStatus status);

    List<NoticeEntity> findByStatusAndEffectiveEndAtBefore(NoticeStatus status, Instant now);

    List<NoticeEntity> findByStatusAndEffectiveStartAtBeforeAndEffectiveEndAtAfter(
        NoticeStatus status, Instant startAt, Instant endAt);

    List<NoticeEntity> findByStatusInOrderByCreatedAtDesc(Collection<NoticeStatus> statusList);
}
