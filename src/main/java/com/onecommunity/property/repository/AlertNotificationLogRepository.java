package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AlertNotificationLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertNotificationLogRepository extends JpaRepository<AlertNotificationLogEntity, Long> {
}
