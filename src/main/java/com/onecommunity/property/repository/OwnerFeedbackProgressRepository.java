package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.OwnerFeedbackProgressEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerFeedbackProgressRepository extends JpaRepository<OwnerFeedbackProgressEntity, Long> {

    List<OwnerFeedbackProgressEntity> findByFeedbackIdOrderByCreatedAtAsc(Long feedbackId);

    Optional<OwnerFeedbackProgressEntity> findFirstByFeedbackIdAndActionTypeOrderByCreatedAtDesc(Long feedbackId, String actionType);

    long deleteByFeedbackIdIn(List<Long> feedbackIds);
}
