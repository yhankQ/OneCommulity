package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.NoticeReceiptEntity;
import com.onecommunity.property.domain.model.NoticeReceiptType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeReceiptRepository extends JpaRepository<NoticeReceiptEntity, Long> {

    Optional<NoticeReceiptEntity> findByNoticeIdAndUserIdAndReceiptType(Long noticeId, Long userId,
        NoticeReceiptType receiptType);

    long countByNoticeIdAndReceiptType(Long noticeId, NoticeReceiptType receiptType);

    List<NoticeReceiptEntity> findByNoticeId(Long noticeId);

    Page<NoticeReceiptEntity> findByNoticeIdOrderByCreatedAtDesc(Long noticeId, Pageable pageable);

    Page<NoticeReceiptEntity> findByNoticeIdAndReceiptTypeOrderByCreatedAtDesc(Long noticeId, NoticeReceiptType receiptType,
        Pageable pageable);

    List<NoticeReceiptEntity> findByCreatedAtBetween(Instant from, Instant to);

    List<NoticeReceiptEntity> findByNoticeIdIn(Collection<Long> noticeIds);

    void deleteByNoticeId(Long noticeId);
}
