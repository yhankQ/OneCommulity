package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AlertSmsTestRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.AlertEventEntity;
import com.onecommunity.property.domain.entity.AlertNotificationLogEntity;
import com.onecommunity.property.repository.AlertEventRepository;
import com.onecommunity.property.repository.AlertNotificationLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final AlertEventRepository alertEventRepository;
    private final AlertNotificationLogRepository alertNotificationLogRepository;

    public AlertService(AlertEventRepository alertEventRepository, AlertNotificationLogRepository alertNotificationLogRepository) {
        this.alertEventRepository = alertEventRepository;
        this.alertNotificationLogRepository = alertNotificationLogRepository;
    }

    @Transactional
    public Map<String, Object> smsTest(AlertSmsTestRequest request) {
        AlertNotificationLogEntity log = new AlertNotificationLogEntity();
        log.setAlertEventId(0L);
        log.setChannel("SMS");
        log.setReceiverMobile(request.getMobile());
        log.setProvider("MOCK");
        log.setProviderRequestId("SMS-" + UUID.randomUUID().toString().replace("-", ""));
        log.setSendStatus("SUCCESS");
        log.setSentAt(Instant.now());
        alertNotificationLogRepository.save(log);
        return Map.of(
            "sent", true,
            "mobile", request.getMobile(),
            "requestId", log.getProviderRequestId(),
            "content", request.getContent() == null ? "测试短信" : request.getContent());
    }

    public PagedResponse<AlertEventEntity> events(int page, int size, String type, String status) {
        Page<AlertEventEntity> result = alertEventRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!isBlank(type)) {
                predicates.add(cb.equal(root.get("alertType"), type.trim().toUpperCase()));
            }
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "triggeredAt")));
        return PagedResponse.of(result.getContent(), page, size, result.getTotalElements());
    }

    public AlertEventEntity eventDetail(Long id) {
        return alertEventRepository.findById(id)
            .orElseThrow(() -> new BizException("ALERT_EVENT_NOT_FOUND", "alert event not found"));
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
