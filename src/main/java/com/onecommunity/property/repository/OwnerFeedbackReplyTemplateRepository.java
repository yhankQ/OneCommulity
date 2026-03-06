package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.OwnerFeedbackReplyTemplateEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerFeedbackReplyTemplateRepository extends JpaRepository<OwnerFeedbackReplyTemplateEntity, Long> {

    List<OwnerFeedbackReplyTemplateEntity> findByEnabledOrderBySortNoAscCreatedAtAsc(boolean enabled);

    List<OwnerFeedbackReplyTemplateEntity> findAllByOrderBySortNoAscCreatedAtAsc();
}

